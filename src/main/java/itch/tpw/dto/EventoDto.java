package itch.tpw.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EventoDto {
    private Long idEvento;
    private String titulo;
    private Integer cupoMaximo;
    private String estado;      // PROGRAMADO, EN_RIESGO, ..., FINALIZADO
    private Integer estatus;    // 1 activo, 0 borrado
}