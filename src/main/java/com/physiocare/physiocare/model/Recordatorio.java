package com.physiocare.physiocare.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "recordatorio")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Recordatorio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_recordatorio")
    private Long idRecordatorio;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_cita", nullable = false)
    private Cita cita;

    @Column(name = "fecha_envio")
    private LocalDateTime fechaEnvio;

    @Column(length = 30)
    private String canal; // EMAIL, SMS, WHATSAPP

    @Column(name = "estado_envio", length = 20)
    private String estadoEnvio; // PENDIENTE, ENVIADO, FALLIDO
}