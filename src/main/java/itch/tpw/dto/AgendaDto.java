package itch.tpw.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

//horario de un evento, tal como lo devuelve ms-agenda (GET /api/agenda/evento/{eventoId})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AgendaDto {
    private Long idAgenda;
    private Long eventoId;
    private String tituloEvento;
    private LocalDate fechaInicio;
    private LocalDate fechaFin;
    private LocalTime horaInicio;
    private LocalTime horaFin;
    private String estadoDisponibilidad;
}
