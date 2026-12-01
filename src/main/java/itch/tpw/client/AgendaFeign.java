package itch.tpw.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import itch.tpw.dto.AgendaDto;

//name = nombre de ms-agenda en Eureka.
//IMPORTANTE: revisa el nombre real en http://localhost:8761 (columna Application) o en el
//@FeignClient del AgendaClient de ms-eventos, y cambia "ms-agenda" si es otro.
@FeignClient(name = "ms-agenda", contextId = "agendaFeign", path = "/api/agenda")
public interface AgendaFeign {

    @GetMapping("/evento/{eventoId}")
    List<AgendaDto> getByEvento(@PathVariable("eventoId") Long eventoId);
}
