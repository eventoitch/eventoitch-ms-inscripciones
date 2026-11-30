package itch.tpw.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UsuarioDto {
    private Long id;
    private String nombre;
    private String apellidos;
    private String numeroControl;
    private String tipoUsuario;   // ESTUDIANTE, DOCENTE, ...
    private Integer estado;       // 1 activo
}