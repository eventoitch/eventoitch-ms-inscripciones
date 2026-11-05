package itch.tpw.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import itch.tpw.dto.EventoDto;

//name = nombre del servicio en Eureka
@FeignClient(name = "eventos", path = "/api/eventos")
public interface EventoFeign {

    @GetMapping("/{id}")
    EventoDto obtenerEvento(@PathVariable("id") Long id);

    @GetMapping("/titulo/{titulo}")
    List<EventoDto> buscarPorTitulo(@PathVariable("titulo") String titulo);
    
    @GetMapping("/estado/{estado}")
    List<EventoDto> buscarPorEstado(@PathVariable("estado") String estado);
}