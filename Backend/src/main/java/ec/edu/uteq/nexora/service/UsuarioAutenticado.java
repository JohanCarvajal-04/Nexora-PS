package ec.edu.uteq.nexora.service;

/** Quién hace la petición. Los controladores lo reciben con @AuthenticationPrincipal. */
public record UsuarioAutenticado(Long idUsuario, String nombreUsuario, String rol, Long idSesion) {
}
