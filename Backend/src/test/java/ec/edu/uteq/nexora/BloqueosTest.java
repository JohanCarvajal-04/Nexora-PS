package ec.edu.uteq.nexora;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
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
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Map;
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

/** RF-09, RF-20 y RN-08 (A12, SD-03) contra un PostgreSQL real. */
@SpringBootTest
@AutoConfigureMockMvc
class BloqueosTest {
    private static final String CLAVE = "clave-de-prueba";
    private static final String BLOQUEOS = "/api/v1/bloqueos";
    /** Un lunes futuro; los médicos de prueba atienden los lunes de 08:00 a 12:00. */
    private static final LocalDate LUNES = LocalDate.now().plusDays(7)
            .with(TemporalAdjusters.next(DayOfWeek.MONDAY));

    @Autowired MockMvc web;
    @Autowired UsuarioRepository usuarios;
    @Autowired RolRepository roles;
    @Autowired PasswordEncoder codificador;
    @Autowired JdbcTemplate sql;

    private Long idAdmin;
    private String admin;
    private Long medico;
    private Long otro;

    @BeforeEach
    void preparar() throws Exception {
        limpiar();
        idAdmin = crearCuenta("jefa", "Administrador");
        admin = token("jefa");
        Long especialidad = id("insert into nexora.especialidad (nombre) values ('Pediatría') "
                + "returning id_especialidad");
        medico = crearMedico("Valeria", especialidad);
        otro = crearMedico("Esteban", especialidad);
        id("insert into nexora.paciente (tipo_identificacion, numero_identificacion, nombres, apellidos, "
                + "fecha_nacimiento, direccion, telefono) values ('Cedula', '9900000001', 'Paciente', 'Reservado', "
                + "'1990-01-01', 'd', 't') returning id_paciente");
    }

    /** Las otras clases de prueba borran médicos y cuentas. El historial es de solo inserción. */
    @AfterEach
    void limpiar() {
        sql.execute("alter table nexora.historial_cita disable trigger user; delete from nexora.historial_cita; "
                + "alter table nexora.historial_cita enable trigger user");
        for (String tabla : new String[] {"alerta", "cita", "paciente", "bloqueo", "horario_atencion", "medico",
            "especialidad", "sesion", "usuario"}) {
            sql.update("delete from nexora." + tabla);
        }
    }

    private Long id(String consulta, Object... valores) {
        return sql.queryForObject(consulta, Long.class, valores);
    }

    private Long crearCuenta(String usuario, String rol) {
        return usuarios.save(new Usuario(usuario, codificador.encode(CLAVE), roles.findByNombre(rol).orElseThrow(),
                EstadoUsuario.ACTIVO)).getId();
    }

    private String token(String usuario) throws Exception {
        return JsonPath.read(enviar("POST", "/api/v1/auth/login", null,
                "{\"usuario\":\"%s\",\"clave\":\"%s\"}".formatted(usuario, CLAVE)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(), "$.token");
    }

    private ResultActions enviar(String metodo, String ruta, String token, String cuerpo) throws Exception {
        var p = request(HttpMethod.valueOf(metodo), ruta).contentType(MediaType.APPLICATION_JSON).content(cuerpo);
        return web.perform(token == null ? p : p.header("Authorization", "Bearer " + token));
    }

    private Long crearMedico(String nombres, Long especialidad) {
        Long id = id("insert into nexora.medico (nombres, apellidos, id_especialidad) values (?, 'Prueba', ?) "
                + "returning id_medico", nombres, especialidad);
        sql.update("insert into nexora.horario_atencion (id_medico, dia_semana, hora_inicio, hora_fin) "
                + "values (?, 1, '08:00', '12:00')", id);
        return id;
    }

    private Long crearCita(Long idMedico, String inicio, String fin) {
        return id("insert into nexora.cita (id_medico, id_paciente, id_tipo_consulta, fecha_hora_inicio, "
                + "fecha_hora_fin, motivo_codigo) select ?, id_paciente, id_tipo_consulta, ?::timestamptz, "
                + "?::timestamptz, 'M' from nexora.paciente, nexora.tipo_consulta where nombre = 'Seguimiento' "
                + "returning id_cita", idMedico, LUNES + " " + inicio + "-05", LUNES + " " + fin + "-05");
    }

    private static String cuerpo(String tipo, Long idMedico, String inicio, String fin) {
        return "{\"tipo\":\"%s\",\"idMedico\":%s,\"inicio\":\"%s\",\"fin\":\"%s\",\"motivo\":\" Prueba \"}"
                .formatted(tipo, idMedico, inicio, fin);
    }

    private static String hora(String hora) {
        return LUNES + "T" + hora;
    }

    private ResultActions registrar(String tipo, Long idMedico, String inicio, String fin) throws Exception {
        return enviar("POST", BLOQUEOS, admin, cuerpo(tipo, idMedico, inicio, fin));
    }

    private static int leerId(ResultActions r) throws Exception {
        return JsonPath.read(r.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(),
                "$.id");
    }

    private Long contar(String consulta) {
        return id("select count(*) from nexora." + consulta);
    }

    @Test
    void unFeriadoSobreTresCitasMuestraLasTresYNoLasCambia() throws Exception {
        Long una = crearCita(medico, "08:00", "08:30");
        Long dos = crearCita(medico, "09:00", "09:30");
        Long tres = crearCita(otro, "10:00", "10:30");
        Long cancelada = crearCita(otro, "11:00", "11:30");
        sql.update("update nexora.cita set estado = 'Confirmada' where id_cita = ?", dos);
        sql.update("update nexora.cita set estado = 'Cancelada', motivo_cancelacion = 'x' where id_cita = ?",
                cancelada);

        String r = registrar("FERIADO", null, hora("00:00"), LUNES.plusDays(1) + "T00:00")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.medico").value(nullValue()))
                .andExpect(jsonPath("$.motivo").value("Prueba")).andExpect(jsonPath("$.inicio").value(hora("00:00")))
                .andExpect(jsonPath("$.citasAfectadas[*].id",
                        contains(una.intValue(), dos.intValue(), tres.intValue())))
                .andExpect(jsonPath("$.citasAfectadas[2].medico").value("Esteban Prueba"))
                .andExpect(jsonPath("$.citasAfectadas[2].inicio").value(hora("10:00")))
                .andReturn().getResponse().getContentAsString();
        assertThat(r).doesNotContain("Reservado", "9900000001");

        assertThat(contar("alerta where tipo = 'CitaAfectada' and estado = 'Pendiente'")).isEqualTo(3);
        assertThat(contar("cita where estado = 'Programada'")).isEqualTo(2);
        assertThat(contar("cita where estado = 'Confirmada' and version = 1")).isEqualTo(1);
        Map<String, Object> evento = sql.queryForMap(
                "select tipo_evento, estado_nuevo, id_usuario from nexora.historial_cita where id_cita = ?", dos);
        assertThat(evento).containsEntry("tipo_evento", "Afectacion").containsEntry("estado_nuevo", "Confirmada")
                .containsEntry("id_usuario", idAdmin);
        assertThat(contar("historial_cita")).isEqualTo(3);
    }

    @Test
    void laAusenciaSoloAfectaASuMedicoYNoALasCitasContiguas() throws Exception {
        crearCita(medico, "08:00", "08:30");
        Long dentro = crearCita(medico, "08:30", "09:00");
        crearCita(medico, "09:00", "09:30");
        crearCita(otro, "08:30", "09:00");
        registrar("AUSENCIA", medico, hora("08:30"), hora("09:00")).andExpect(status().isCreated())
                .andExpect(jsonPath("$.medico.nombre").value("Valeria Prueba"))
                .andExpect(jsonPath("$.citasAfectadas[*].id", contains(dentro.intValue())));
    }

    @Test
    void alCorregirLasFechasActualizaLasAlertasSinRepetirlas() throws Exception {
        Long una = crearCita(medico, "08:00", "08:30");
        Long dos = crearCita(medico, "09:00", "09:30");
        Long tres = crearCita(medico, "10:00", "10:30");
        String ruta = BLOQUEOS + "/" + leerId(registrar("AUSENCIA", medico, hora("08:00"), hora("09:30")));

        enviar("PATCH", ruta, admin, "{\"motivo\":\"Otro\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.motivo").value("Otro")).andExpect(jsonPath("$.fin").value(hora("09:30")))
                .andExpect(jsonPath("$.citasAfectadas", hasSize(2)));
        assertThat(contar("alerta")).isEqualTo(2);

        enviar("PATCH", ruta, admin, "{\"inicio\":\"%s\",\"fin\":\"%s\"}".formatted(hora("09:00"), hora("11:00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.citasAfectadas[*].id", contains(dos.intValue(), tres.intValue())));
        assertThat(sql.queryForObject("select estado from nexora.alerta where id_cita = ?", String.class, una))
                .isEqualTo("Resuelta");
        assertThat(contar("alerta")).isEqualTo(3);

        enviar("PATCH", ruta, admin, "{\"inicio\":\"%s\"}".formatted(hora("08:00"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.citasAfectadas", hasSize(3)));
        assertThat(contar("alerta where estado = 'Pendiente'")).isEqualTo(3);
        assertThat(contar("historial_cita")).isEqualTo(4);
    }

    @Test
    void listaVigentesYPasados() throws Exception {
        crearCita(medico, "08:00", "08:30");
        int futuro = leerId(registrar("CIERRE", null, hora("08:00"), hora("09:00")));
        sql.update("insert into nexora.bloqueo (tipo, fecha_hora_inicio, fecha_hora_fin, motivo) "
                + "values ('Feriado', now() - interval '3 days', now() - interval '2 days', 'viejo'), "
                + "('Feriado', now() - interval '1 hour', now() + interval '1 hour', 'en curso')");
        enviar("GET", BLOQUEOS, admin, "").andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].motivo").value("en curso"))
                .andExpect(jsonPath("$[0].citasAfectadas", hasSize(0)))
                .andExpect(jsonPath("$[1].id").value(futuro))
                .andExpect(jsonPath("$[1].citasAfectadas", hasSize(1)));
        enviar("GET", BLOQUEOS + "?pasados=true", admin, "").andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].motivo").value("viejo"));
    }

    @ParameterizedTest
    @CsvSource({"08:00,08:00", "09:00,08:00", "8,09:00", "08:00:30,09:00", "24:00,24:30"})
    void rechazaPeriodosNoValidos(String inicio, String fin) throws Exception {
        registrar("FERIADO", null, hora(inicio), hora(fin)).andExpect(status().isBadRequest());
        assertThat(contar("bloqueo")).isZero();
    }

    @Test
    void rechazaDatosQueNoCorrespondenAlTipo() throws Exception {
        registrar("AUSENCIA", null, hora("08:00"), hora("09:00")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("La ausencia necesita un médico."));
        registrar("FERIADO", medico, hora("08:00"), hora("09:00")).andExpect(status().isBadRequest());
        registrar("AUSENCIA", 0L, hora("08:00"), hora("09:00")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("El médico no existe."));
        registrar("OTRO", null, hora("08:00"), hora("09:00")).andExpect(status().isBadRequest());
        registrar("FERIADO", null, "2020-01-01T00:00", "2020-01-02T00:00").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("El periodo ya terminó."));
        registrar("FERIADO", null, "2030-02-30T00:00", "2030-03-02T00:00").andExpect(status().isBadRequest());
        enviar("POST", BLOQUEOS, admin, cuerpo("FERIADO", null, hora("08:00"), hora("09:00"))
                .replace("Prueba", "")).andExpect(status().isBadRequest());
        assertThat(contar("bloqueo")).isZero();
    }

    @Test
    void unaCorreccionNoValidaNoCambiaNada() throws Exception {
        crearCita(medico, "08:00", "08:30");
        String ruta = BLOQUEOS + "/" + leerId(registrar("AUSENCIA", medico, hora("08:00"), hora("09:00")));
        enviar("PATCH", ruta, admin, "{\"fin\":\"%s\"}".formatted(hora("07:00"))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("El final debe ser posterior al inicio."));
        enviar("PATCH", ruta, admin, "{\"motivo\":\" \"}").andExpect(status().isBadRequest());
        enviar("PATCH", BLOQUEOS + "/0", admin, "{\"motivo\":\"x\"}").andExpect(status().isNotFound());
        enviar("GET", BLOQUEOS, admin, "").andExpect(jsonPath("$[0].fin").value(hora("09:00")))
                .andExpect(jsonPath("$[0].citasAfectadas", hasSize(1)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Recepcionista", "Médico"})
    void soloElAdministradorGestionaBloqueos(String rol) throws Exception {
        int id = leerId(registrar("CIERRE", null, hora("08:00"), hora("09:00")));
        crearCuenta("otra", rol);
        String token = token("otra");
        enviar("GET", BLOQUEOS, token, "").andExpect(status().isForbidden());
        enviar("POST", BLOQUEOS, token, cuerpo("CIERRE", null, hora("08:00"), hora("09:00")))
                .andExpect(status().isForbidden());
        enviar("PATCH", BLOQUEOS + "/" + id, token, "{\"motivo\":\"x\"}").andExpect(status().isForbidden());
        enviar("GET", BLOQUEOS, null, "").andExpect(status().isUnauthorized());
    }
}
