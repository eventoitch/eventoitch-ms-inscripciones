package itch.tpw.client;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import feign.FeignException;
import itch.tpw.dto.AgendaDto;
import lombok.AllArgsConstructor;

@Component
@AllArgsConstructor
public class AgendaClient {

    private AgendaFeign agendaFeign;

    //horarios (sesiones) de un evento en el microservicio de agenda
    public List<AgendaDto> getByEvento(Long eventoId) {
        try {
            List<AgendaDto> horarios = agendaFeign.getByEvento(eventoId);
            return horarios != null ? horarios : new ArrayList<>();
        } catch (FeignException.NotFound e) {
            //evento sin horario registrado
            return new ArrayList<>();
        } catch (FeignException.Unauthorized | FeignException.Forbidden e) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "El microservicio de agenda rechazo el token o el rol");
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "El microservicio de agenda no esta disponible");
        }
    }
}
