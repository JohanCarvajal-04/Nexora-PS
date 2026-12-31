package ec.edu.uteq.nexora;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import ec.edu.uteq.nexora.repository.EstadoUsuario;
import ec.edu.uteq.nexora.repository.RolRepository;
import ec.edu.uteq.nexora.repository.Usuario;
import ec.edu.uteq.nexora.repository.UsuarioRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** RF-07 (A12, SD-13) contra un PostgreSQL real. */
@SpringBootTest
@AutoConfigureMockMvc
class MedicosTest {
    private static final String CLAVE = "clave-de-prueba";
    private static final String MEDICOS = "/api/v1/medicos";
    private static final String ESPECIALIDADES = "/api/v1/especialidades";

    @Autowired MockMvc web;
    @Autowired UsuarioRepository usuarios;
    @Autowired RolRepository roles;
    @Autowired PasswordEncoder codificador;
    @Autowired JdbcTemplate sql;

    private String admin;
    private Long pediatria;

    @BeforeEach
    void preparar() throws Exception {
        limpiar();
        crearCuenta("jefa", "Administrador", EstadoUsuario.ACTIVO);
        admin = token("jefa");
        pediatria = id(enviar("POST", ESPECIALIDADES, admin, "{\"nombre\":\"Pediatría\"}")
                .andExpect(status().isCreated()));
    }

    /** Las otras clases de prueba borran las cuentas: no debe quedar un médico que las use. */
    @AfterEach
    void limpiar() {
        sql.update("delete from nexora.medico");
        sql.update("delete from nexora.especialidad");
        sql.update("delete from nexora.sesion");
        sql.update("delete from nexora.usuario");
    }

    private ResultActions enviar(String metodo, String ruta, String token, String cuerpo) throws Exception {
        var p = request(HttpMethod.valueOf(metodo), ruta).contentType(MediaType.APPLICATION_JSON).content(cuerpo);
        return web.perform(token == null ? p : p.header("Authorization", "Bearer " + token));
    }

    private static Long id(ResultActions r) throws Exception {
        return JsonPath.<Number>read(r.andReturn().getResponse().getContentAsString(), "$.id").longValue();
    }

    private Long crearCuenta(String usuario, String rol, EstadoUsuario estado) {
        return usuarios.save(new Usuario(usuario, codificador.encode(CLAVE),
                roles.findByNombre(rol).orElseThrow(), estado)).getId();
    }

    private String token(String usuario) throws Exception {
        return JsonPath.read(enviar("POST", "/api/v1/auth/login", null,
                "{\"usuario\":\"%s\",\"clave\":\"%s\"}".formatted(usuario, CLAVE)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(), "$.token");
    }

    private String medico(String nombres, String apellidos, String estado) {
        return "{\"nombres\":\"%s\",\"apellidos\":\"%s\",\"idEspecialidad\":%d,\"estado\":\"%s\"}"
                .formatted(nombres, apellidos, pediatria, estado);
    }

    private Long crearMedico(String nombres, String apellidos, String estado) throws Exception {
        return id(enviar("POST", MEDICOS, admin, medico(nombres, apellidos, estado)).andExpect(status().isCreated()));
    }

    private ResultActions vincular(Long idMedico, Long idUsuario) throws Exception {
        return enviar("PUT", MEDICOS + "/" + idMedico + "/cuenta", admin, "{\"idUsuario\":" + idUsuario + "}");
    }

    @Test
    void registraUnMedicoYQuitaEspaciosDeLosExtremos() throws Exception {
        enviar("POST", MEDICOS, admin, medico(" Valeria ", " Ruiz ", "ACTIVO")).andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombres").value("Valeria")).andExpect(jsonPath("$.apellidos").value("Ruiz"))
                .andExpect(jsonPath("$.especialidad.nombre").value("Pediatría"))
                .andExpect(jsonPath("$.estado").value("ACTIVO")).andExpect(jsonPath("$.cuenta").value(nullValue()));
        assertThat(sql.queryForObject("select estado from nexora.medico", String.class)).isEqualTo("Activo");
    }

    @Test
    void recepcionSoloVeLosActivosYSinSuCuenta() throws Exception {
        Long activo = crearMedico("Valeria", "Ruiz", "ACTIVO");
        crearMedico("Esteban", "Alba", "INACTIVO");
        vincular(activo, crearCuenta("vruiz", "Médico", EstadoUsuario.ACTIVO)).andExpect(status().isOk());
        crearCuenta("recepcion", "Recepcionista", EstadoUsuario.ACTIVO);
        String recepcion = token("recepcion");

        enviar("GET", MEDICOS, admin, "").andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].apellidos").value("Alba"))
                .andExpect(jsonPath("$[1].cuenta.usuario").value("vruiz"));
        enviar("GET", MEDICOS + "?estado=INACTIVO", admin, "").andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].apellidos").value("Alba"));
        for (String ruta : new String[] {MEDICOS, MEDICOS + "?estado=INACTIVO"}) {
            enviar("GET", ruta, recepcion, "").andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].apellidos").value("Ruiz"))
                    .andExpect(jsonPath("$[0].cuenta").value(nullValue()));
        }
    }

    @Test
    void modificaSoloLoQueLlegaYNoBorraAlDesactivar() throws Exception {
        Long id = crearMedico("Valeria", "Ruiz", "ACTIVO");
        Long cardiologia = id(enviar("POST", ESPECIALIDADES, admin, "{\"nombre\":\"Cardiología\"}"));
        enviar("PATCH", MEDICOS + "/" + id, admin, "{\"estado\":\"INACTIVO\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("INACTIVO")).andExpect(jsonPath("$.nombres").value("Valeria"))
                .andExpect(jsonPath("$.especialidad.nombre").value("Pediatría"));
        enviar("PATCH", MEDICOS + "/" + id, admin, "{\"nombres\":\"Vera\",\"idEspecialidad\":" + cardiologia + "}")
                .andExpect(status().isOk());
        enviar("GET", MEDICOS, admin, "").andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nombres").value("Vera"))
                .andExpect(jsonPath("$[0].estado").value("INACTIVO"))
                .andExpect(jsonPath("$[0].especialidad.nombre").value("Cardiología"));
    }

    @ParameterizedTest
    @CsvSource({"Valeria,''", "Ruiz,'  '", "ACTIVO,OTRO", "nombres,otro"})
    void rechazaDatosNoValidos(String bueno, String malo) throws Exception {
        enviar("POST", MEDICOS, admin, medico("Valeria", "Ruiz", "ACTIVO").replace(bueno, malo))
                .andExpect(status().isBadRequest());
        assertThat(sql.queryForObject("select count(*) from nexora.medico", Long.class)).isZero();
    }

    @Test
    void rechazaTextosLargosBlancosYEspecialidadInexistente() throws Exception {
        Long id = crearMedico("Valeria", "Ruiz", "ACTIVO");
        enviar("POST", MEDICOS, admin, medico("a".repeat(81), "Ruiz", "ACTIVO")).andExpect(status().isBadRequest());
        enviar("POST", MEDICOS, admin, "{\"nombres\":\"A\",\"apellidos\":\"B\",\"idEspecialidad\":0,"
                + "\"estado\":\"ACTIVO\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("La especialidad no existe."));
        enviar("PATCH", MEDICOS + "/" + id, admin, "{\"nombres\":\" \"}").andExpect(status().isBadRequest());
        enviar("PATCH", MEDICOS + "/" + id, admin, "{\"idEspecialidad\":0}").andExpect(status().isBadRequest());
        enviar("PATCH", MEDICOS + "/0", admin, "{\"nombres\":\"Ana\"}").andExpect(status().isNotFound());
        enviar("GET", MEDICOS + "?estado=OTRO", admin, "").andExpect(status().isBadRequest());
    }

    @Test
    void vinculaUnaCuentaDeMedicoUnaSolaVez() throws Exception {
        Long uno = crearMedico("Valeria", "Ruiz", "ACTIVO");
        Long otro = crearMedico("Esteban", "Alba", "ACTIVO");
        Long cuenta = crearCuenta("vruiz", "Médico", EstadoUsuario.ACTIVO);
        Long segunda = crearCuenta("ealba", "Médico", EstadoUsuario.ACTIVO);

        vincular(uno, cuenta).andExpect(status().isOk()).andExpect(jsonPath("$.cuenta.id").value(cuenta))
                .andExpect(jsonPath("$.especialidad.nombre").value("Pediatría"));
        vincular(uno, segunda).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("El médico ya tiene una cuenta vinculada."));
        vincular(otro, cuenta).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Esa cuenta ya está vinculada a otro médico."));
        vincular(otro, segunda).andExpect(status().isOk());
    }

    @Test
    void noVinculaCuentasInactivasDeOtroRolOInexistentes() throws Exception {
        Long id = crearMedico("Valeria", "Ruiz", "ACTIVO");
        Long cuenta = crearCuenta("libre", "Médico", EstadoUsuario.ACTIVO);
        vincular(id, crearCuenta("inactivo", "Médico", EstadoUsuario.INACTIVO)).andExpect(status().isConflict());
        vincular(id, crearCuenta("recepcion", "Recepcionista", EstadoUsuario.ACTIVO))
                .andExpect(status().isConflict());
        vincular(id, 0L).andExpect(status().isNotFound());
        vincular(0L, cuenta).andExpect(status().isNotFound());
        vincular(id, null).andExpect(status().isBadRequest());
        assertThat(sql.queryForObject("select id_usuario from nexora.medico", Long.class)).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Pediatría", " pediatría "})
    void noRepiteEspecialidades(String nombre) throws Exception {
        enviar("POST", ESPECIALIDADES, admin, "{\"nombre\":\"" + nombre + "\"}").andExpect(status().isConflict());
        enviar("POST", ESPECIALIDADES, admin, "{\"nombre\":\" \"}").andExpect(status().isBadRequest());
        enviar("GET", ESPECIALIDADES, admin, "").andExpect(jsonPath("$", hasSize(1)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Recepcionista", "Médico"})
    void losDemasRolesNoCambianMedicos(String rol) throws Exception {
        Long id = crearMedico("Valeria", "Ruiz", "ACTIVO");
        Long cuenta = crearCuenta("otra", rol, EstadoUsuario.ACTIVO);
        String token = token("otra");
        enviar("POST", MEDICOS, token, medico("A", "B", "ACTIVO")).andExpect(status().isForbidden());
        enviar("PATCH", MEDICOS + "/" + id, token, "{\"estado\":\"INACTIVO\"}").andExpect(status().isForbidden());
        enviar("PUT", MEDICOS + "/" + id + "/cuenta", token, "{\"idUsuario\":" + cuenta + "}")
                .andExpect(status().isForbidden());
        enviar("GET", ESPECIALIDADES, token, "").andExpect(status().isForbidden());
        enviar("POST", ESPECIALIDADES, token, "{\"nombre\":\"Otra\"}").andExpect(status().isForbidden());
        enviar("GET", MEDICOS, null, "").andExpect(status().isUnauthorized());
    }

    @Test
    void unMedicoSoloVeSuFicha() throws Exception {
        Long suyo = crearMedico("Valeria", "Ruiz", "ACTIVO");
        crearMedico("Esteban", "Alba", "ACTIVO");
        Long cuenta = crearCuenta("vruiz", "Médico", EstadoUsuario.ACTIVO);
        String token = token("vruiz");
        enviar("GET", MEDICOS, token, "").andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        vincular(suyo, cuenta).andExpect(status().isOk());
        enviar("GET", MEDICOS, token, "").andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(suyo)).andExpect(jsonPath("$[0].cuenta").value(nullValue()));
    }

    @Test
    void laMigracionCreaLosTiposDeConsulta() {
        assertThat(sql.queryForList("select nombre from nexora.tipo_consulta order by nombre", String.class))
                .containsExactly("Primera consulta", "Seguimiento");
    }
}
