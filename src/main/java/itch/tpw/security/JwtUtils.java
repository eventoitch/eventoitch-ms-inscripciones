package itch.tpw.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

/**
 * Utilidades para leer el JWT en los controladores. El usuarioId llega como número JSON,
 * por eso se lee como Number.
 */
public final class JwtUtils {

    private JwtUtils() {
    }

    public static Long usuarioId(Jwt jwt) {
        return jwt.<Number>getClaim("usuarioId").longValue();
    }

    public static String rol(Jwt jwt) {
        return jwt.getClaimAsString("rol");
    }

    /** ORGANIZADOR y ADMINISTRADOR pueden ver recursos de cualquier usuario. */
    public static boolean esStaff(Jwt jwt) {
        String rol = rol(jwt);
        return "ORGANIZADOR".equals(rol) || "ADMINISTRADOR".equals(rol);
    }

    /** Un usuario que no es staff solo puede tocar lo suyo; si no, responde 403. */
    public static void exigirPropietario(Jwt jwt, Long estudianteId) {
        if (!esStaff(jwt) && !usuarioId(jwt).equals(estudianteId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tiene permisos para acceder a este recurso");
        }
    }
}
