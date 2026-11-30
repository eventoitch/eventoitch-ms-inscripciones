package itch.tpw.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import itch.tpw.dto.UsuarioDto;
import itch.tpw.dto.UsuarioPaginaDto;

@FeignClient(name = "ms-usuarios", contextId = "usuarioFeign", path = "/api/v1/usuarios")
public interface UsuarioFeign {

    @GetMapping("/{id}")
    UsuarioDto obtenerUsuario(@PathVariable("id") Long id);

    @GetMapping
    UsuarioPaginaDto buscarPorNombre(@RequestParam("nombre") String nombre);
}