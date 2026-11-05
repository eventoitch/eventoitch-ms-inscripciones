package itch.tpw.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import itch.tpw.dto.UsuarioDto;

@FeignClient(name = "usuarios", path = "/api/usuarios")
public interface UsuarioFeign {

    @GetMapping("/{id}")
    UsuarioDto obtenerUsuario(@PathVariable("id") Long id);

    @GetMapping("/nombre/{nombre}")
    List<UsuarioDto> buscarPorNombre(@PathVariable("nombre") String nombre);
}