package com.physiocare.physiocare.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

@Entity
@Table(name = "nota_evolucion")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotaEvolucion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_nota")
    private Long idNota;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_expediente", nullable = false)
    private ExpedienteClinico expediente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_fisioterapeuta", nullable = false)
    private Fisioterapeuta fisioterapeuta;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(columnDefinition = "TEXT")
    private String subjetivo;

    @Column(columnDefinition = "TEXT")
    private String objetivo;

    @Column(name = "plan_tratamiento", columnDefinition = "TEXT")
    private String planTratamiento;
}