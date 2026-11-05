package itch.tpw.client;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import feign.FeignException;
import itch.tpw.dto.EventoDto;
import lombok.AllArgsConstructor;

@Component
@AllArgsConstructor
public class EventoClient {

    private EventoFeign eventoFeign;

    //consultar un evento por id en el microservicio de eventos
    public EventoDto obtenerEvento(Long eventoId) {
        try {
            return eventoFeign.obtenerEvento(eventoId);
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "El evento no existe con el ID: " + eventoId);
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "El microservicio de eventos no esta disponible");
        }
    }

    //buscar eventos por titulo en el microservicio de eventos
    public List<EventoDto> buscarPorTitulo(String titulo) {
        try {
            return eventoFeign.buscarPorTitulo(titulo);
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "El microservicio de eventos no esta disponible");
        }
    }
    
  //buscar eventos por estado en el microservicio de eventos
    public List<EventoDto> buscarPorEstado(String estado) {
        try {
            return eventoFeign.buscarPorEstado(estado);
        } catch (FeignException.BadRequest e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Estado de evento invalido: " + estado
                    + ". Usa PROGRAMADO, EN_RIESGO, MANTENIDO, REPROGRAMADO, CAMBIO_UBICACION, CANCELADO o FINALIZADO");
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "El microservicio de eventos no esta disponible");
        }
    }
}