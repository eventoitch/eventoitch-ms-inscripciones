package itch.tpw.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EventoDto {
    private Long id;
    private String titulo;
    private Integer cupoMaximo;
    private String estado;
    private Integer totalSesiones;
}