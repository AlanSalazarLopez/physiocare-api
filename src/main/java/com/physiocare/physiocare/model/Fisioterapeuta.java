package com.physiocare.physiocare.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "fisioterapeuta")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Fisioterapeuta {

    @Id
    @Column(name = "id_usuario")
    private Long idUsuario;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "id_usuario")
    private Usuario usuario;

    @Column(name = "nombre_completo", nullable = false, length = 100)
    private String nombreCompleto;

    @Column(length = 20)
    private String telefono;

    @Column(length = 150)
    private String correo;

    @Column(nullable = false, length = 100)
    private String especialidad;
}