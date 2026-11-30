package itch.tpw.client;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import feign.FeignException;
import itch.tpw.dto.UsuarioDto;
import lombok.AllArgsConstructor;

@Component
@AllArgsConstructor
public class UsuarioClient {

    private UsuarioFeign usuarioFeign;

    //consultar un estudiante por id en el microservicio de usuarios
    public UsuarioDto obtenerUsuario(Long usuarioId) {
        try {
            return usuarioFeign.obtenerUsuario(usuarioId);
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "El estudiante no existe con el ID: " + usuarioId);
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "El microservicio de usuarios no esta disponible");
        }
    }

    //buscar estudiantes por nombre o apellidos en el microservicio de usuarios
    public List<UsuarioDto> buscarPorNombre(String nombre) {
        try {
        	return usuarioFeign.buscarPorNombre(nombre).getContent();
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "El microservicio de usuarios no esta disponible");
        }
    }
}