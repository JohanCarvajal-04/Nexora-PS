package ec.edu.uteq.nexora;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import ec.edu.uteq.nexora.repository.EstadoUsuario;
import ec.edu.uteq.nexora.repository.RolRepository;
import ec.edu.uteq.nexora.repository.Usuario;
import ec.edu.uteq.nexora.repository.UsuarioRepository;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

/** RF-04, RF-05, RF-06 y RN-11 (A12, SD-02) contra un PostgreSQL real. */
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class PacientesTest {
    private static final String CLAVE = "clave-de-prueba";
    private static final String PACIENTES = "/api/v1/pacientes";
    private static final String CONTACTO = "{\"nombre\":\"Marta Demo\",\"telefono\":\"0990000103\","
            + "\"autorizado\":true}";

    @Autowired MockMvc web;
    @Autowired UsuarioRepository usuarios;
    @Autowired RolRepository roles;
    @Autowired PasswordEncoder codificador;
    @Autowired JdbcTemplate sql;
    @Autowired TransactionTemplate transaccion;

    private String recepcion;

    @BeforeEach
    void preparar() throws Exception {
        limpiar();
        recepcion = entrar("recepcion", "Recepcionista");
    }

    @AfterEach
    void limpiar() {
        for (String tabla : new String[] {"contacto_alternativo", "paciente", "sesion", "usuario"}) {
            sql.update("delete from nexora." + tabla);
        }
    }

    private String entrar(String usuario, String rol) throws Exception {
        usuarios.save(new Usuario(usuario, codificador.encode(CLAVE), roles.findByNombre(rol).orElseThrow(),
                EstadoUsuario.ACTIVO));
        return JsonPath.read(enviar("POST", "/api/v1/auth/login", null,
                "{\"usuario\":\"%s\",\"clave\":\"%s\"}".formatted(usuario, CLAVE)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(), "$.token");
    }

    private ResultActions enviar(String metodo, String ruta, String token, String cuerpo) throws Exception {
        var p = request(HttpMethod.valueOf(metodo), ruta).contentType(MediaType.APPLICATION_JSON).content(cuerpo);
        return web.perform(token == null ? p : p.header("Authorization", "Bearer " + token));
    }

    private ResultActions buscar(String q, String token) throws Exception {
        return web.perform(get(PACIENTES).queryParam("q", q).header("Authorization", "Bearer " + token));
    }

    private static String paciente(String tipo, String numero, String apellidos, String correo, String contacto) {
        return ("{\"tipoIdentificacion\":\"%s\",\"numeroIdentificacion\":\"%s\",\"nombres\":\"Luna\","
                + "\"apellidos\":\"%s\",\"fechaNacimiento\":\"1990-05-10\",\"direccion\":\"Calle Demo\","
                + "\"telefono\":\"0990000001\",\"correo\":%s,\"contactoAlternativo\":%s}")
                .formatted(tipo, numero, apellidos, correo, contacto);
    }

    private static String cedula(String numero, String apellidos) {
        return paciente("Cedula", numero, apellidos, "\"luna@example.com\"", "null");
    }

    private static String cambio(String correo, String contacto) {
        return "{\"direccion\":\" Calle Nueva \",\"telefono\":\"+593990000002\",\"correo\":%s,"
                .formatted(correo) + "\"contactoAlternativo\":%s}".formatted(contacto);
    }

    private Long registrar(String cuerpo) throws Exception {
        return JsonPath.<Number>read(enviar("POST", PACIENTES, recepcion, cuerpo).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id").longValue();
    }

    private ResultActions actualizar(Long id, String cuerpo) throws Exception {
        return enviar("PUT", PACIENTES + "/" + id + "/contacto", recepcion, cuerpo);
    }

    private Long contar(String tabla) {
        return sql.queryForObject("select count(*) from nexora." + tabla, Long.class);
    }

    @Test
    void registraSinContactoYQuitaEspacios() throws Exception {
        enviar("POST", PACIENTES, recepcion, cedula("9900000001", " Demo Vera "))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.apellidos").value("Demo Vera"))
                .andExpect(jsonPath("$.fechaNacimiento").value("1990-05-10"))
                .andExpect(jsonPath("$.contactoPendiente").value(false))
                .andExpect(jsonPath("$.contactoAlternativo").value(nullValue()));
        assertThat(sql.queryForObject("select apellidos from nexora.paciente", String.class)).isEqualTo("Demo Vera");
        assertThat(contar("contacto_alternativo")).isZero();
    }

    @Test
    void registraConContactoAutorizadoYAvisaSiFaltaElCorreo() throws Exception {
        enviar("POST", PACIENTES, recepcion, paciente("Pasaporte", "ab-123", "Demo", "null", CONTACTO))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.numeroIdentificacion").value("AB-123"))
                .andExpect(jsonPath("$.contactoPendiente").value(true))
                .andExpect(jsonPath("$.contactoAlternativo.nombre").value("Marta Demo"));
        assertThat(sql.queryForObject("select autorizacion_uso and fecha_autorizacion is not null "
                + "from nexora.contacto_alternativo", Boolean.class)).isTrue();
    }

    @Test
    void rechazaElMismoTipoYNumero() throws Exception {
        registrar(paciente("Pasaporte", "AB1", "Demo", "null", "null"));
        enviar("POST", PACIENTES, recepcion, paciente("Pasaporte", "ab1", "Otro", "null", "null"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Ya existe un paciente con esa identificación."));
        registrar(paciente("Otro", "AB1", "Otro", "null", "null"));
        assertThat(contar("paciente")).isEqualTo(2);
    }

    /** El segundo registro pasa la comprobación previa y choca con la restricción de la base. */
    @Test
    void dosRegistrosALaVezDejanUnSoloPaciente(CapturedOutput registro) throws Exception {
        try (var hilo = Executors.newSingleThreadExecutor()) {
            Future<Integer> segundo = transaccion.execute(t -> {
                sql.update("insert into nexora.paciente (tipo_identificacion, numero_identificacion, nombres, "
                        + "apellidos, fecha_nacimiento, direccion, telefono) values ('Cedula', '9900000001', 'Luna', "
                        + "'Demo', '1990-01-01', 'd', '0990000001')");
                Future<Integer> peticion = hilo.submit(() -> enviar("POST", PACIENTES, recepcion,
                        cedula("9900000001", "Demo")).andReturn().getResponse().getStatus());
                esperarBloqueo();
                return peticion;
            });
            assertThat(segundo.get(10, TimeUnit.SECONDS)).isEqualTo(409);
        }
        assertThat(contar("paciente")).isEqualTo(1);
        assertThat(registro.getOut()).contains("uq_paciente_identificacion").doesNotContain("9900000001");
    }

    private void esperarBloqueo() {
        for (int i = 0; i < 100; i++) {
            if (sql.queryForObject("select count(*) from pg_locks where not granted", Long.class) > 0) {
                return;
            }
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(50));
        }
        throw new AssertionError("El segundo registro no llegó a la base.");
    }

    @Test
    void buscaPorNumeroExactoOPorParteDelApellido() throws Exception {
        registrar(cedula("9900000001", "Demo Vera"));
        registrar(cedula("9900000002", "Alba Demo"));
        registrar(paciente("Pasaporte", "XY-9", "Ruiz", "null", "null"));

        buscar("9900000001", recepcion).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].apellidos").value("Demo Vera"));
        buscar("990000", recepcion).andExpect(jsonPath("$", hasSize(0)));
        buscar(" demo ", recepcion).andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].apellidos").value("Alba Demo"));
        buscar("xy-9", recepcion).andExpect(jsonPath("$", hasSize(1)));
        buscar("Luna", recepcion).andExpect(jsonPath("$", hasSize(0)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"garcia nunez", "GARCÍA", "García Núñez", "nuñez"})
    void laBusquedaNoDistingueTildes(String q) throws Exception {
        registrar(cedula("9900000001", "García Núñez"));
        registrar(cedula("9900000002", "Demo"));
        buscar(q, recepcion).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].apellidos").value("García Núñez"));
    }

    @Test
    void laBaseRechazaOtroTipoDeIdentificacion() {
        assertThatThrownBy(() -> sql.update("insert into nexora.paciente (tipo_identificacion, "
                + "numero_identificacion, nombres, apellidos, fecha_nacimiento, direccion, telefono) values "
                + "('Licencia', '1', 'Luna', 'Demo', '1990-01-01', 'd', '0990000001')"))
                .hasMessageContaining("ck_paciente_tipo_identificacion");
    }

    @ParameterizedTest
    @ValueSource(strings = {"%", "_", "\\", "' or 1=1 --", "\u0301"})
    void losComodinesSeBuscanComoTexto(String q) throws Exception {
        registrar(cedula("9900000001", "Demo"));
        buscar(q, recepcion).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void laBusquedaExigeUnCriterioYTieneUnMaximo() throws Exception {
        buscar(" ", recepcion).andExpect(status().isBadRequest());
        buscar("a\u0000b", recepcion).andExpect(status().isBadRequest());
        buscar("a".repeat(81), recepcion).andExpect(status().isBadRequest());
        enviar("GET", PACIENTES, recepcion, "").andExpect(status().isBadRequest());
        sql.update("insert into nexora.paciente (tipo_identificacion, numero_identificacion, nombres, apellidos, "
                + "fecha_nacimiento, direccion, telefono) select 'Otro', 'D' || n, 'Luna', 'Demo', '1990-01-01', "
                + "'d', '0990000001' from generate_series(1, 60) n");
        buscar("demo", recepcion).andExpect(jsonPath("$", hasSize(50)));
    }

    @Test
    void elMedicoBuscaPeroNoRecibeDatosDeMas() throws Exception {
        registrar(paciente("Cedula", "9900000001", "Demo", "\"luna@example.com\"", CONTACTO));
        String medico = entrar("medico", "Médico");
        buscar("demo", medico).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].numeroIdentificacion").value("9900000001"))
                .andExpect(jsonPath("$[0].correo").value("luna@example.com"))
                .andExpect(jsonPath("$[0].fechaNacimiento").value(nullValue()))
                .andExpect(jsonPath("$[0].direccion").value(nullValue()))
                .andExpect(jsonPath("$[0].telefono").value(nullValue()))
                .andExpect(jsonPath("$[0].contactoAlternativo").value(nullValue()));
        buscar("demo", recepcion).andExpect(jsonPath("$[0].contactoAlternativo.telefono").value("0990000103"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Administrador", "Médico"})
    void soloRecepcionRegistraYActualiza(String rol) throws Exception {
        Long id = registrar(cedula("9900000001", "Demo"));
        String token = entrar("otra", rol);
        enviar("POST", PACIENTES, token, cedula("9900000002", "Demo")).andExpect(status().isForbidden());
        enviar("PUT", PACIENTES + "/" + id + "/contacto", token, cambio("null", "null"))
                .andExpect(status().isForbidden());
        assertThat(contar("paciente")).isEqualTo(1);
    }

    @Test
    void elAdministradorNoBuscaYSinSesionNoSeEntra() throws Exception {
        buscar("demo", entrar("jefa", "Administrador")).andExpect(status().isForbidden());
        enviar("GET", PACIENTES + "?q=demo", null, "").andExpect(status().isUnauthorized());
        enviar("POST", PACIENTES, null, cedula("9900000001", "Demo")).andExpect(status().isUnauthorized());
        enviar("PUT", PACIENTES + "/1/contacto", null, cambio("null", "null")).andExpect(status().isUnauthorized());
    }

    @Test
    void actualizaSoloElContactoYConservaLaIdentidad() throws Exception {
        Long id = registrar(cedula("9900000001", "Demo"));
        String cuerpo = cambio("null", CONTACTO).replaceFirst("\\{",
                "{\"apellidos\":\"Cambiado\",\"numeroIdentificacion\":\"1\",");
        actualizar(id, cuerpo).andExpect(status().isOk()).andExpect(jsonPath("$.apellidos").value("Demo"))
                .andExpect(jsonPath("$.numeroIdentificacion").value("9900000001"))
                .andExpect(jsonPath("$.direccion").value("Calle Nueva"))
                .andExpect(jsonPath("$.telefono").value("+593990000002"))
                .andExpect(jsonPath("$.contactoPendiente").value(true))
                .andExpect(jsonPath("$.contactoAlternativo.autorizado").value(true));
        buscar("demo", recepcion).andExpect(jsonPath("$[0].direccion").value("Calle Nueva"));
    }

    @Test
    void actualizaElContactoAlternativoSinDuplicarloNiPerderlo() throws Exception {
        Long id = registrar(paciente("Cedula", "9900000001", "Demo", "null", CONTACTO));
        sql.update("update nexora.contacto_alternativo set fecha_autorizacion = '2020-01-01T00:00:00Z'");
        String anio = "select extract(year from fecha_autorizacion)::int from nexora.contacto_alternativo";

        actualizar(id, cambio("null", "null")).andExpect(status().isOk())
                .andExpect(jsonPath("$.contactoAlternativo.nombre").value("Marta Demo"));
        actualizar(id, cambio("null", CONTACTO)).andExpect(status().isOk());
        assertThat(sql.queryForObject(anio, Integer.class)).isEqualTo(2020);

        actualizar(id, cambio("null", CONTACTO.replace("Marta", "Nora"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.contactoAlternativo.nombre").value("Nora Demo"));
        assertThat(sql.queryForObject(anio, Integer.class)).isGreaterThan(2020);
        assertThat(contar("contacto_alternativo")).isEqualTo(1);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {"true|false", "true|null", "Marta Demo|' '", "0990000103|12",
        "\"nombre\":\"Marta Demo\",|''", "\"telefono\":\"0990000103\",|''"})
    void rechazaElContactoIncompletoOSinAutorizacion(String bueno, String malo) throws Exception {
        String contacto = CONTACTO.replace(bueno, malo);
        enviar("POST", PACIENTES, recepcion, paciente("Cedula", "9900000001", "Demo", "null", contacto))
                .andExpect(status().isBadRequest());
        assertThat(contar("paciente")).isZero();

        Long id = registrar(cedula("9900000001", "Demo"));
        actualizar(id, cambio("null", contacto)).andExpect(status().isBadRequest());
        assertThat(sql.queryForObject("select direccion from nexora.paciente", String.class)).isEqualTo("Calle Demo");
        assertThat(contar("contacto_alternativo")).isZero();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {"Cedula|DNI", "9900000001|99000", "9900000001|99-0000001",
        "9900000001|''", "Luna|' '", "Demo|''", "Calle Demo|' '", "0990000001|099 000", "0990000001|12345",
        "luna@example.com|luna", "luna@example.com|luna@example", "luna@example.com|''", "1990-05-10|2999-01-01",
        "1990-05-10|0190-05-10", "1990-05-10|10/05/1990", "Luna|Lu\\u0000na"})
    void rechazaDatosNoValidos(String bueno, String malo) throws Exception {
        enviar("POST", PACIENTES, recepcion, paciente("Cedula", "9900000001", "Demo", "\"luna@example.com\"", "null")
                .replace(bueno, malo)).andExpect(status().isBadRequest());
        assertThat(contar("paciente")).isZero();
    }

    @ParameterizedTest
    @CsvSource({"Luna,80", "Demo,80", "Calle,200"})
    void respetaLasLongitudesDeLaBase(String campo, int maximo) throws Exception {
        String base = paciente("Cedula", "9900000001", "Demo", "null", "null").replace("Calle Demo", "Calle");
        enviar("POST", PACIENTES, recepcion, base.replace(campo, "a".repeat(maximo + 1)))
                .andExpect(status().isBadRequest());
        enviar("POST", PACIENTES, recepcion, base.replace(campo, "a".repeat(maximo)))
                .andExpect(status().isCreated());
    }

    @Test
    void aceptaQuienNacioHoy() throws Exception {
        String hoy = LocalDate.now(ZoneId.of("America/Guayaquil")).toString();
        registrar(cedula("9900000001", "Demo").replace("1990-05-10", hoy));
    }

    @Test
    void actualizarUnPacienteInexistenteResponde404() throws Exception {
        actualizar(0L, cambio("null", "null")).andExpect(status().isNotFound());
        actualizar(0L, "{}").andExpect(status().isBadRequest());
    }
}
