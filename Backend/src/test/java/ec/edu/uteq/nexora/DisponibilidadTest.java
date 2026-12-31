package ec.edu.uteq.nexora;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import java.util.Arrays;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** RF-10, RF-09 y RN-06 (A12, SD-04) contra un PostgreSQL real. */
@SpringBootTest
@AutoConfigureMockMvc
class DisponibilidadTest {
    private static final String CLAVE = "clave-de-prueba";
    /** Un lunes futuro: la franja de prueba es de lunes, de 08:00 a 10:00. */
    private static final LocalDate LUNES = LocalDate.now().plusDays(7)
            .with(TemporalAdjusters.next(DayOfWeek.MONDAY));

    @Autowired MockMvc web;
    @Autowired UsuarioRepository usuarios;
    @Autowired RolRepository roles;
    @Autowired PasswordEncoder codificador;
    @Autowired JdbcTemplate sql;

    private Long idRecepcion;
    private String recepcion;
    private Long medico;
    private Long otro;
    private Long tipo;

    @BeforeEach
    void preparar() throws Exception {
        limpiar();
        idRecepcion = crearCuenta("recepcion", "Recepcionista");
        recepcion = token("recepcion");
        Long especialidad = id("insert into nexora.especialidad (nombre) values ('Pediatría') "
                + "returning id_especialidad");
        medico = crearMedico(especialidad);
        otro = crearMedico(especialidad);
        tipo = id("select id_tipo_consulta from nexora.tipo_consulta where nombre = 'Seguimiento'");
        id("insert into nexora.paciente (tipo_identificacion, numero_identificacion, nombres, apellidos, "
                + "fecha_nacimiento, direccion, telefono) values ('Cedula', '9900000001', 'P', 'P', '1990-01-01', "
                + "'d', 't') returning id_paciente");
    }

    /** Las otras clases de prueba borran médicos y cuentas: no debe quedar nada que los use. */
    @AfterEach
    void limpiar() {
        for (String tabla : new String[] {"cita", "solicitud_excepcional", "paciente", "bloqueo", "horario_atencion",
            "duracion_consulta", "medico", "especialidad", "sesion", "usuario"}) {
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
        return JsonPath.read(web.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"%s\",\"clave\":\"%s\"}".formatted(usuario, CLAVE)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.token");
    }

    private Long crearMedico(Long especialidad) {
        Long id = id("insert into nexora.medico (nombres, apellidos, id_especialidad) values ('M', 'Prueba', ?) "
                + "returning id_medico", especialidad);
        sql.update("insert into nexora.horario_atencion (id_medico, dia_semana, hora_inicio, hora_fin) "
                + "values (?, 1, '08:00', '10:00')", id);
        sql.update("insert into nexora.duracion_consulta (id_medico, id_tipo_consulta, duracion_minutos) "
                + "select ?, id_tipo_consulta, 30 from nexora.tipo_consulta where nombre = 'Seguimiento'", id);
        return id;
    }

    /** En hora de Ecuador, como la guarda la base. */
    private static String momento(LocalDate dia, String hora) {
        return dia + " " + hora + "-05";
    }

    private Long crearCita(String inicio, String fin, Long solicitud) {
        return id("insert into nexora.cita (id_medico, id_paciente, id_tipo_consulta, id_solicitud, "
                + "fecha_hora_inicio, fecha_hora_fin, motivo_codigo) select ?, id_paciente, ?, ?, ?::timestamptz, "
                + "?::timestamptz, 'M' from nexora.paciente returning id_cita", medico, tipo, solicitud,
                momento(LUNES, inicio), momento(LUNES, fin));
    }

    private void bloquear(String clase, Long idMedico, String inicio, String fin) {
        sql.update("insert into nexora.bloqueo (id_medico, tipo, fecha_hora_inicio, fecha_hora_fin, motivo) "
                + "values (?, ?, ?::timestamptz, ?::timestamptz, 'prueba')", idMedico, clase, inicio, fin);
    }

    private ResultActions consultar(Long idMedico, Object fecha, Object idTipo, String token) throws Exception {
        return web.perform(get("/api/v1/medicos/{id}/disponibilidad", idMedico).param("fecha", fecha.toString())
                .param("tipo", idTipo.toString()).header("Authorization", "Bearer " + token));
    }

    private void esperar(Long idMedico, String... horas) throws Exception {
        String[] inicios = Arrays.stream(horas).map(h -> LUNES + "T" + h).toArray(String[]::new);
        consultar(idMedico, LUNES, tipo, recepcion).andExpect(status().isOk())
                .andExpect(jsonPath("$.intervalos[*].inicio", contains(inicios)))
                .andExpect(jsonPath("$.motivo").value(nullValue()));
    }

    private void esperarVacio(LocalDate fecha, Object idTipo, String motivo) throws Exception {
        consultar(medico, fecha, idTipo, recepcion).andExpect(status().isOk())
                .andExpect(jsonPath("$.intervalos", hasSize(0))).andExpect(jsonPath("$.motivo").value(motivo));
    }

    @Test
    void ofreceLaFranjaCompletaConLaDuracionDelMedico() throws Exception {
        esperar(medico, "08:00", "08:30", "09:00", "09:30");
        consultar(medico, LUNES, tipo, recepcion).andExpect(jsonPath("$.minutos").value(30))
                .andExpect(jsonPath("$.intervalos[3].fin").value(LUNES + "T10:00"));
    }

    @Test
    void excluyeCitasActivasYSobrecuposPeroNoLasCanceladas() throws Exception {
        Long cita = crearCita("08:30", "09:00", null);
        esperar(medico, "08:00", "09:00", "09:30");
        Long solicitud = id("insert into nexora.solicitud_excepcional (id_usuario_solicitante, "
                + "id_usuario_autorizador, id_medico, id_paciente, id_tipo_consulta, fecha_hora_inicio, "
                + "fecha_hora_fin, justificacion, estado, motivo_decision, fecha_decision) select ?, ?, ?, "
                + "id_paciente, ?, ?::timestamptz, ?::timestamptz, 'j', 'Autorizada', 'm', now() "
                + "from nexora.paciente returning id_solicitud", idRecepcion, idRecepcion, medico, tipo,
                momento(LUNES, "09:00"), momento(LUNES, "09:30"));
        crearCita("09:00", "09:30", solicitud);
        esperar(medico, "08:00", "09:30");
        sql.update("update nexora.cita set estado = 'Cancelada', motivo_cancelacion = 'x' where id_cita = ?", cita);
        esperar(medico, "08:00", "08:30", "09:30");
        esperar(otro, "08:00", "08:30", "09:00", "09:30");
    }

    @Test
    void laAusenciaSoloAfectaASuMedicoYElFeriadoATodos() throws Exception {
        bloquear("Ausencia", medico, momento(LUNES, "07:00"), momento(LUNES, "09:00"));
        esperar(medico, "09:00", "09:30");
        esperar(otro, "08:00", "08:30", "09:00", "09:30");
        bloquear("Feriado", null, momento(LUNES.minusDays(1), "00:00"), momento(LUNES.plusDays(1), "00:00"));
        esperarVacio(LUNES, tipo, "No quedan intervalos libres ese día.");
        consultar(otro, LUNES, tipo, recepcion).andExpect(jsonPath("$.intervalos", hasSize(0)));
    }

    @Test
    void elBloqueoDelDiaAnteriorNoSeAdelantaPorLaZonaHoraria() throws Exception {
        bloquear("Cierre", null, momento(LUNES.minusDays(1), "00:00"), momento(LUNES, "00:00"));
        esperar(medico, "08:00", "08:30", "09:00", "09:30");
    }

    @Test
    void explicaPorQueNoHayIntervalos() throws Exception {
        esperarVacio(LUNES.plusDays(1), tipo, "El médico no atiende ese día.");
        esperarVacio(LUNES.minusWeeks(5), tipo, "La fecha ya pasó.");
        esperarVacio(LUNES, id("select id_tipo_consulta from nexora.tipo_consulta where nombre = 'Primera consulta'"),
                "El médico no tiene definida la duración de Primera consulta.");
        sql.update("update nexora.horario_atencion set estado = 'Inactivo'");
        esperarVacio(LUNES, tipo, "El médico no atiende ese día.");
        sql.update("update nexora.medico set estado = 'Inactivo'");
        esperarVacio(LUNES, tipo, "El médico está inactivo.");
    }

    @Test
    void unMedicoSoloConsultaLaSuya() throws Exception {
        Long cuenta = crearCuenta("doctora", "Médico");
        String token = token("doctora");
        consultar(medico, LUNES, tipo, token).andExpect(status().isForbidden());
        sql.update("update nexora.medico set id_usuario = ? where id_medico = ?", cuenta, medico);
        consultar(medico, LUNES, tipo, token).andExpect(status().isOk())
                .andExpect(jsonPath("$.intervalos", hasSize(4)));
        consultar(otro, LUNES, tipo, token).andExpect(status().isForbidden());
        consultar(0L, LUNES, tipo, token).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {"04-01-2027", "2027-02-30", "hoy", ""})
    void rechazaFechasNoValidas(String fecha) throws Exception {
        consultar(medico, fecha, tipo, recepcion).andExpect(status().isBadRequest());
    }

    @Test
    void respondeNoEncontradoYRechazaOtrosAccesos() throws Exception {
        consultar(0L, LUNES, tipo, recepcion).andExpect(status().isNotFound());
        consultar(medico, LUNES, 0, recepcion).andExpect(status().isNotFound());
        crearCuenta("jefa", "Administrador");
        consultar(medico, LUNES, tipo, token("jefa")).andExpect(status().isForbidden());
        web.perform(get("/api/v1/medicos/{id}/disponibilidad", medico)).andExpect(status().isUnauthorized());
    }

    @Test
    void listaLosTiposDeConsulta() throws Exception {
        web.perform(get("/api/v1/tipos-consulta").header("Authorization", "Bearer " + recepcion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nombre", contains("Primera consulta", "Seguimiento")));
        web.perform(get("/api/v1/tipos-consulta")).andExpect(status().isUnauthorized());
    }
}
