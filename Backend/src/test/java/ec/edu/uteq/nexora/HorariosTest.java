package ec.edu.uteq.nexora;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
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

/** RF-08 (A12, SD-13) contra un PostgreSQL real. */
@SpringBootTest
@AutoConfigureMockMvc
class HorariosTest {
    private static final String CLAVE = "clave-de-prueba";

    @Autowired MockMvc web;
    @Autowired UsuarioRepository usuarios;
    @Autowired RolRepository roles;
    @Autowired PasswordEncoder codificador;
    @Autowired JdbcTemplate sql;

    private String admin;
    private Long medico;
    private Long otro;

    @BeforeEach
    void preparar() throws Exception {
        limpiar();
        admin = tokenNuevo("jefa", "Administrador");
        Long especialidad = sql.queryForObject(
                "insert into nexora.especialidad (nombre) values ('Pediatría') returning id_especialidad", Long.class);
        medico = crearMedico("Valeria", especialidad);
        otro = crearMedico("Esteban", especialidad);
    }

    /** Las otras clases de prueba borran médicos y cuentas: no debe quedar nada que los use. */
    @AfterEach
    void limpiar() {
        for (String tabla : new String[] {"horario_atencion", "duracion_consulta", "medico", "especialidad", "sesion",
            "usuario"}) {
            sql.update("delete from nexora." + tabla);
        }
    }

    private Long crearMedico(String nombres, Long especialidad) {
        return sql.queryForObject("insert into nexora.medico (nombres, apellidos, id_especialidad) "
                + "values (?, 'Prueba', ?) returning id_medico", Long.class, nombres, especialidad);
    }

    private String tokenNuevo(String usuario, String rol) throws Exception {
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

    private static String horarios(Long idMedico) {
        return "/api/v1/medicos/" + idMedico + "/horarios";
    }

    private static String duraciones(Long idMedico) {
        return "/api/v1/medicos/" + idMedico + "/duraciones";
    }

    private static String franja(int dia, String inicio, String fin) {
        return "{\"dia\":%d,\"inicio\":\"%s\",\"fin\":\"%s\"}".formatted(dia, inicio, fin);
    }

    private ResultActions agregar(Long idMedico, int dia, String inicio, String fin) throws Exception {
        return enviar("POST", horarios(idMedico), admin, franja(dia, inicio, fin));
    }

    private Long idFranja(int dia, String inicio, String fin) throws Exception {
        return JsonPath.<Number>read(agregar(medico, dia, inicio, fin).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id").longValue();
    }

    private Long tipo(String nombre) {
        return sql.queryForObject("select id_tipo_consulta from nexora.tipo_consulta where nombre = ?", Long.class,
                nombre);
    }

    @Test
    void agregaFranjasYLasOrdenaPorDiaYHora() throws Exception {
        agregar(medico, 3, "08:00", "12:00").andExpect(status().isCreated())
                .andExpect(jsonPath("$.inicio").value("08:00")).andExpect(jsonPath("$.fin").value("12:00"))
                .andExpect(jsonPath("$.estado").value("ACTIVO"));
        agregar(medico, 1, "14:00", "18:00").andExpect(status().isCreated());
        agregar(medico, 1, "08:00", "12:00").andExpect(status().isCreated());
        enviar("GET", horarios(medico), admin, "").andExpect(status().isOk())
                .andExpect(jsonPath("$[*].dia", contains(1, 1, 3)))
                .andExpect(jsonPath("$[*].inicio", contains("08:00", "14:00", "08:00")));
        assertThat(sql.queryForObject("select min(hora_inicio)::text from nexora.horario_atencion", String.class))
                .isEqualTo("08:00:00");
    }

    @Test
    void rechazaLaSuperpuestaYAceptaLaContigua() throws Exception {
        idFranja(1, "08:00", "12:00");
        agregar(medico, 1, "11:59", "13:00").andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("La franja se cruza con otra del mismo día."));
        agregar(medico, 1, "08:00", "12:00").andExpect(status().isConflict());
        agregar(medico, 1, "12:00", "13:00").andExpect(status().isCreated());
        agregar(medico, 2, "08:00", "12:00").andExpect(status().isCreated());
        agregar(otro, 1, "08:00", "12:00").andExpect(status().isCreated());
    }

    @Test
    void unaFranjaDesactivadaDejaLibreSuHoraYNoVuelveSiSeCruza() throws Exception {
        Long id = idFranja(1, "08:00", "12:00");
        String ruta = horarios(medico) + "/" + id;
        enviar("PATCH", ruta, admin, "{\"estado\":\"INACTIVO\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("INACTIVO")).andExpect(jsonPath("$.inicio").value("08:00"));
        agregar(medico, 1, "10:00", "14:00").andExpect(status().isCreated());
        enviar("PATCH", ruta, admin, "{\"estado\":\"ACTIVO\"}").andExpect(status().isConflict());
        enviar("PATCH", ruta, admin, "{\"estado\":\"ACTIVO\",\"fin\":\"10:00\"}").andExpect(status().isOk());
        enviar("GET", horarios(medico), admin, "").andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void modificaDiaYHorasSinCruzarse() throws Exception {
        idFranja(1, "08:00", "12:00");
        String ruta = horarios(medico) + "/" + idFranja(2, "08:00", "12:00");
        enviar("PATCH", ruta, admin, "{\"dia\":1}").andExpect(status().isConflict());
        enviar("PATCH", ruta, admin, franja(1, "13:00", "17:00")).andExpect(status().isOk())
                .andExpect(jsonPath("$.dia").value(1)).andExpect(jsonPath("$.fin").value("17:00"));
        enviar("PATCH", ruta, admin, "{\"fin\":\"13:00\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("La hora final debe ser posterior a la inicial."));
        enviar("GET", horarios(medico), admin, "").andExpect(jsonPath("$[1].fin").value("17:00"));
    }

    @ParameterizedTest
    @CsvSource({"0,08:00,12:00", "8,08:00,12:00", "1,12:00,08:00", "1,08:00,08:00", "1,08:00,24:00", "1,8,12:00",
        "1,08:00:30,12:00"})
    void rechazaFranjasNoValidas(int dia, String inicio, String fin) throws Exception {
        agregar(medico, dia, inicio, fin).andExpect(status().isBadRequest());
        enviar("GET", horarios(medico), admin, "").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void laDuracionDependeDelMedicoYDelTipo() throws Exception {
        enviar("GET", duraciones(medico), admin, "").andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].minutos", everyItem(nullValue())));
        String primera = "/" + tipo("Primera consulta");
        enviar("PUT", duraciones(medico) + primera, admin, "{\"minutos\":45}").andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("Primera consulta")).andExpect(jsonPath("$.minutos").value(45));
        enviar("PUT", duraciones(medico) + "/" + tipo("Seguimiento"), admin, "{\"minutos\":30}")
                .andExpect(status().isOk());
        enviar("PUT", duraciones(otro) + primera, admin, "{\"minutos\":20}").andExpect(status().isOk());
        enviar("PUT", duraciones(medico) + primera, admin, "{\"minutos\":60}").andExpect(status().isOk());

        enviar("GET", duraciones(medico), admin, "")
                .andExpect(jsonPath("$[?(@.tipo == 'Primera consulta')].minutos", contains(60)))
                .andExpect(jsonPath("$[?(@.tipo == 'Seguimiento')].minutos", contains(30)));
        enviar("GET", duraciones(otro), admin, "")
                .andExpect(jsonPath("$[?(@.tipo == 'Primera consulta')].minutos", contains(20)))
                .andExpect(jsonPath("$[?(@.tipo == 'Seguimiento')].minutos", contains(nullValue())));
        assertThat(sql.queryForObject("select count(*) from nexora.duracion_consulta", Long.class)).isEqualTo(3);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"minutos\":0}", "{\"minutos\":-5}", "{\"minutos\":1441}", "{}"})
    void rechazaMinutosNoValidos(String cuerpo) throws Exception {
        enviar("PUT", duraciones(medico) + "/" + tipo("Seguimiento"), admin, cuerpo)
                .andExpect(status().isBadRequest());
    }

    @Test
    void respondeNoEncontrado() throws Exception {
        Long id = idFranja(1, "08:00", "12:00");
        agregar(0L, 1, "08:00", "12:00").andExpect(status().isNotFound());
        enviar("GET", horarios(0L), admin, "").andExpect(status().isNotFound());
        enviar("GET", duraciones(0L), admin, "").andExpect(status().isNotFound());
        enviar("PATCH", horarios(otro) + "/" + id, admin, "{\"dia\":2}").andExpect(status().isNotFound());
        enviar("PUT", duraciones(0L) + "/" + tipo("Seguimiento"), admin, "{\"minutos\":30}")
                .andExpect(status().isNotFound());
        enviar("PUT", duraciones(medico) + "/0", admin, "{\"minutos\":30}").andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Recepcionista", "Médico"})
    void soloElAdministradorConfigura(String rol) throws Exception {
        Long id = idFranja(1, "08:00", "12:00");
        String token = tokenNuevo("otra", rol);
        enviar("GET", horarios(medico), token, "").andExpect(status().isForbidden());
        enviar("POST", horarios(medico), token, franja(2, "08:00", "12:00")).andExpect(status().isForbidden());
        enviar("PATCH", horarios(medico) + "/" + id, token, "{\"dia\":2}").andExpect(status().isForbidden());
        enviar("GET", duraciones(medico), token, "").andExpect(status().isForbidden());
        enviar("PUT", duraciones(medico) + "/" + tipo("Seguimiento"), token, "{\"minutos\":30}")
                .andExpect(status().isForbidden());
        enviar("GET", horarios(medico), null, "").andExpect(status().isUnauthorized());
    }
}
