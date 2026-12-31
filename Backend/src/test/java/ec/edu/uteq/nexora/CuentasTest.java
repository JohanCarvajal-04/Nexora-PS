package ec.edu.uteq.nexora;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import ec.edu.uteq.nexora.repository.EstadoUsuario;
import ec.edu.uteq.nexora.repository.RolRepository;
import ec.edu.uteq.nexora.repository.Usuario;
import ec.edu.uteq.nexora.repository.UsuarioRepository;
import java.util.Map;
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

/** RF-03 y RF-02 (A12, SD-15) contra un PostgreSQL real. */
@SpringBootTest
@AutoConfigureMockMvc
class CuentasTest {
    private static final String CLAVE = "clave-de-prueba";
    private static final String ANA = """
            {"usuario":"ana","clave":"clave-de-prueba","rol":"Recepcionista","estado":"ACTIVO"}""";

    @Autowired MockMvc web;
    @Autowired UsuarioRepository usuarios;
    @Autowired RolRepository roles;
    @Autowired PasswordEncoder codificador;
    @Autowired JdbcTemplate sql;

    private Long idAdmin;
    private String admin;

    @BeforeEach
    void preparar() throws Exception {
        sql.update("delete from nexora.sesion");
        sql.update("delete from nexora.usuario");
        idAdmin = usuarios.save(new Usuario("jefa", codificador.encode(CLAVE),
                roles.findByNombre("Administrador").orElseThrow(), EstadoUsuario.ACTIVO)).getId();
        admin = token("jefa");
    }

    private ResultActions enviar(String metodo, String ruta, String token, String cuerpo) throws Exception {
        var p = request(HttpMethod.valueOf(metodo), ruta).contentType(MediaType.APPLICATION_JSON).content(cuerpo);
        return web.perform(token == null ? p : p.header("Authorization", "Bearer " + token));
    }

    private ResultActions login(String usuario) throws Exception {
        return enviar("POST", "/api/v1/auth/login", null,
                "{\"usuario\":\"%s\",\"clave\":\"%s\"}".formatted(usuario, CLAVE));
    }

    private String token(String usuario) throws Exception {
        return JsonPath.read(login(usuario).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(), "$.token");
    }

    private Long crearAna() throws Exception {
        String r = enviar("POST", "/api/v1/usuarios", admin, ANA).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.<Number>read(r, "$.id").longValue();
    }

    @Test
    void laCuentaNuevaPuedeEntrarYNoSeDevuelveSuClave() throws Exception {
        String r = enviar("POST", "/api/v1/usuarios", admin, ANA).andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuario").value("ana")).andExpect(jsonPath("$.rol").value("Recepcionista"))
                .andReturn().getResponse().getContentAsString();
        assertThat(r).doesNotContain(CLAVE, "$2", "credencial", "clave");
        login("ana").andExpect(status().isOk());
        enviar("GET", "/api/v1/usuarios", admin, "").andExpect(status().isOk())
                .andExpect(jsonPath("$[0].usuario").value("ana")).andExpect(jsonPath("$[1].usuario").value("jefa"));
    }

    @Test
    void laCuentaCreadaInactivaNoEntra() throws Exception {
        enviar("POST", "/api/v1/usuarios", admin, ANA.replace("ACTIVO", "INACTIVO")).andExpect(status().isCreated());
        login("ana").andExpect(status().isUnauthorized());
    }

    @Test
    void noSeRepiteElNombreDeUsuario() throws Exception {
        crearAna();
        enviar("POST", "/api/v1/usuarios", admin, ANA).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("El nombre de usuario ya existe."));
    }

    @ParameterizedTest
    @CsvSource({"ana,a b", "ana,an", "clave-de-prueba,corta", "Recepcionista,Jefe", "ACTIVO,OTRO"})
    void rechazaDatosNoValidos(String bueno, String malo) throws Exception {
        enviar("POST", "/api/v1/usuarios", admin, ANA.replace(bueno, malo)).andExpect(status().isBadRequest());
        assertThat(usuarios.count()).isEqualTo(1);
    }

    @Test
    void rechazaUnaClaveQueBcryptCortaria() throws Exception {
        enviar("POST", "/api/v1/usuarios", admin, ANA.replace(CLAVE, "ñ".repeat(40)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void cambiarElRolCortaTodasSusSesionesYDaLosPermisosNuevos() throws Exception {
        Long id = crearAna();
        String una = token("ana");
        String otra = token("ana");
        enviar("GET", "/api/v1/usuarios", una, "").andExpect(status().isForbidden());

        enviar("PATCH", "/api/v1/usuarios/" + id, admin, "{\"rol\":\"Administrador\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("Administrador")).andExpect(jsonPath("$.estado").value("ACTIVO"));

        enviar("GET", "/api/v1/auth/sesion", una, "").andExpect(status().isUnauthorized());
        enviar("GET", "/api/v1/auth/sesion", otra, "").andExpect(status().isUnauthorized());
        Map<String, Object> s = sql.queryForMap("select distinct estado, motivo_revocacion from nexora.sesion "
                + "where id_usuario = ?", id);
        assertThat(s).containsEntry("estado", "Revocada").containsEntry("motivo_revocacion", "Cambio de rol");
        enviar("GET", "/api/v1/usuarios", token("ana"), "").andExpect(status().isOk());
        enviar("GET", "/api/v1/auth/sesion", admin, "").andExpect(status().isOk());
    }

    @Test
    void desactivarCortaLaSesionYReactivarNoLaRevive() throws Exception {
        Long id = crearAna();
        String token = token("ana");
        enviar("PATCH", "/api/v1/usuarios/" + id, admin, "{\"estado\":\"INACTIVO\"}").andExpect(status().isOk());
        enviar("GET", "/api/v1/auth/sesion", token, "").andExpect(status().isUnauthorized());
        login("ana").andExpect(status().isUnauthorized());

        enviar("PATCH", "/api/v1/usuarios/" + id, admin, "{\"estado\":\"ACTIVO\"}").andExpect(status().isOk());
        enviar("GET", "/api/v1/auth/sesion", token, "").andExpect(status().isUnauthorized());
        login("ana").andExpect(status().isOk());
        assertThat(usuarios.existsById(id)).isTrue();
    }

    @Test
    void guardarSinCambiosNoCortaLaSesion() throws Exception {
        Long id = crearAna();
        String token = token("ana");
        enviar("PATCH", "/api/v1/usuarios/" + id, admin, "{\"rol\":\"Recepcionista\",\"estado\":\"ACTIVO\"}")
                .andExpect(status().isOk());
        enviar("GET", "/api/v1/auth/sesion", token, "").andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"rol\":\"Médico\"}", "{\"estado\":\"INACTIVO\"}"})
    void elAdministradorNoSeQuitaElAccesoASiMismo(String cambio) throws Exception {
        enviar("PATCH", "/api/v1/usuarios/" + idAdmin, admin, cambio).andExpect(status().isConflict());
        enviar("GET", "/api/v1/usuarios", admin, "").andExpect(status().isOk());
    }

    @Test
    void cuentaInexistenteORolInexistente() throws Exception {
        enviar("PATCH", "/api/v1/usuarios/999999", admin, "{\"rol\":\"Médico\"}").andExpect(status().isNotFound());
        enviar("PATCH", "/api/v1/usuarios/" + crearAna(), admin, "{\"rol\":\"Jefe\"}")
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Recepcionista", "Médico"})
    void losDemasRolesNoTocanCuentas(String rol) throws Exception {
        enviar("POST", "/api/v1/usuarios", admin, ANA.replace("Recepcionista", rol)).andExpect(status().isCreated());
        String token = token("ana");
        enviar("GET", "/api/v1/usuarios", token, "").andExpect(status().isForbidden());
        enviar("GET", "/api/v1/usuarios/roles", token, "").andExpect(status().isForbidden());
        enviar("POST", "/api/v1/usuarios", token, ANA.replace("ana", "otra")).andExpect(status().isForbidden());
        enviar("PATCH", "/api/v1/usuarios/" + idAdmin, token, "{\"estado\":\"INACTIVO\"}")
                .andExpect(status().isForbidden());
        enviar("POST", "/api/v1/usuarios", null, ANA).andExpect(status().isUnauthorized());
        assertThat(usuarios.count()).isEqualTo(2);
    }
}
