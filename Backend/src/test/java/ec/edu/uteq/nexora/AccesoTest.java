package ec.edu.uteq.nexora;

import static org.hamcrest.Matchers.containsString;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import ec.edu.uteq.nexora.repository.EstadoUsuario;
import ec.edu.uteq.nexora.repository.RolRepository;
import ec.edu.uteq.nexora.repository.Usuario;
import ec.edu.uteq.nexora.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** RF-01, RF-02, RNF-04 y RNF-12 contra un PostgreSQL real (docker-compose.pruebas.yml). */
@SpringBootTest
@AutoConfigureMockMvc
class AccesoTest {
    private static final String CLAVE = "clave-de-prueba";

    @Autowired MockMvc web;
    @Autowired UsuarioRepository usuarios;
    @Autowired RolRepository roles;
    @Autowired PasswordEncoder codificador;
    @Autowired JdbcTemplate sql;

    @BeforeEach
    void cuentas() {
        sql.update("delete from nexora.sesion");
        sql.update("delete from nexora.usuario");
        crear("administrador", "Administrador");
        crear("recepcion", "Recepcionista");
        crear("medico", "Médico");
    }

    private Usuario crear(String nombre, String rol) {
        return usuarios.save(new Usuario(nombre, codificador.encode(CLAVE), roles.findByNombre(rol).orElseThrow(),
                EstadoUsuario.ACTIVO));
    }

    private ResultActions login(String usuario, String clave) throws Exception {
        return web.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"usuario\":\"%s\",\"clave\":\"%s\"}".formatted(usuario, clave)));
    }

    private String token(String usuario) throws Exception {
        return JsonPath.read(login(usuario, CLAVE).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(), "$.token");
    }

    private ResultActions pedir(String ruta, String token) throws Exception {
        return web.perform(get(ruta).header("Authorization", "Bearer " + token));
    }

    private String estadoSesion() {
        return sql.queryForObject("select estado from nexora.sesion", String.class);
    }

    @ParameterizedTest
    @CsvSource({"administrador,Administrador", "recepcion,Recepcionista", "medico,Médico"})
    void cadaRolEntraYRecuperaSuSesion(String usuario, String rol) throws Exception {
        login(usuario, CLAVE).andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value(rol)).andExpect(jsonPath("$.expiracion").exists());
        pedir("/api/v1/auth/sesion", token(usuario)).andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario").value(usuario)).andExpect(jsonPath("$.rol").value(rol));
    }

    @Test
    void credencialesMalasDanElMismoErrorEnTodosLosCasos() throws Exception {
        Usuario inactivo = crear("inactivo", "Recepcionista");
        inactivo.setEstado(EstadoUsuario.INACTIVO);
        usuarios.save(inactivo);
        String claveMala = login("medico", "otra").andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        String sinCuenta = login("nadie", CLAVE).andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        String cuentaInactiva = login("inactivo", CLAVE).andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        assertThat(claveMala).contains("Usuario o contraseña incorrectos")
                .isEqualTo(sinCuenta).isEqualTo(cuentaInactiva);
        assertThat(sql.queryForObject("select count(*) from nexora.sesion", Integer.class)).isZero();
    }

    @Test
    void datosIncompletosDan400() throws Exception {
        login("", CLAVE).andExpect(status().isBadRequest());
        web.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("{mal"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void trasCerrarSesionElMismoTokenNoSirve() throws Exception {
        String token = token("recepcion");
        web.perform(post("/api/v1/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        assertThat(estadoSesion()).isEqualTo("Cerrada");
        pedir("/api/v1/auth/sesion", token).andExpect(status().isUnauthorized());
    }

    @Test
    void cerrarUnaSesionNoCierraLasDemas() throws Exception {
        String una = token("recepcion");
        String otra = token("recepcion");
        web.perform(post("/api/v1/auth/logout").header("Authorization", "Bearer " + una))
                .andExpect(status().isNoContent());
        pedir("/api/v1/auth/sesion", otra).andExpect(status().isOk());
    }

    @Test
    void sinTokenOConTokenAlteradoDa401() throws Exception {
        String token = token("medico");
        web.perform(get("/api/v1/auth/sesion")).andExpect(status().isUnauthorized());
        pedir("/api/v1/auth/sesion", "basura").andExpect(status().isUnauthorized());
        int medio = token.length() - 10;
        char otro = token.charAt(medio) == 'A' ? 'B' : 'A';
        pedir("/api/v1/auth/sesion", token.substring(0, medio) + otro + token.substring(medio + 1))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void soloElAdministradorLlegaAUsuarios() throws Exception {
        pedir("/api/v1/usuarios", token("recepcion")).andExpect(status().isForbidden());
        pedir("/api/v1/usuarios", token("medico")).andExpect(status().isForbidden());
        pedir("/api/v1/usuarios", token("administrador")).andExpect(status().isOk());
    }

    @Test
    void elRolSeLeeDeLaBaseYNoDelToken() throws Exception {
        String token = token("administrador");
        sql.update("update nexora.usuario set id_rol = (select id_rol from nexora.rol where nombre = 'Médico') "
                + "where nombre_usuario = 'administrador'");
        pedir("/api/v1/usuarios", token).andExpect(status().isForbidden());
    }

    @Test
    void cuentaDesactivadaNoContinua() throws Exception {
        String token = token("medico");
        sql.update("update nexora.usuario set estado = 'Inactivo' where nombre_usuario = 'medico'");
        pedir("/api/v1/auth/sesion", token).andExpect(status().isUnauthorized());
    }

    @Test
    void laSesionVencePorInactividadYPorDuracion() throws Exception {
        String inactiva = token("medico");
        sql.update("update nexora.sesion set fecha_emision = now() - interval '2 hours', "
                + "fecha_ultimo_uso = now() - interval '31 minutes'");
        pedir("/api/v1/auth/sesion", inactiva).andExpect(status().isUnauthorized());
        assertThat(estadoSesion()).isEqualTo("Expirada");

        sql.update("delete from nexora.sesion");
        String vencida = token("medico");
        sql.update("update nexora.sesion set fecha_emision = now() - interval '9 hours', "
                + "fecha_expiracion = now() - interval '1 minute'");
        pedir("/api/v1/auth/sesion", vencida).andExpect(status().isUnauthorized());
    }

    @Test
    void laBaseNoGuardaClavesNiTokensLegibles() throws Exception {
        String token = token("medico");
        assertThat(sql.queryForObject("select token_hash from nexora.sesion", String.class))
                .hasSize(64).isNotEqualTo(token);
        assertThat(sql.queryForList("select credencial_derivada from nexora.usuario", String.class))
                .allMatch(c -> c.startsWith("$2")).doesNotHaveDuplicates();
    }

    @Test
    void publicaElContratoOpenApi() throws Exception {
        web.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(content().string(containsString("/api/v1/usuarios/{id}")));
    }
}
