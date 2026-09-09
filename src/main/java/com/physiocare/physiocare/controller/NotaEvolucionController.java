package com.physiocare.physiocare.controller;

import com.physiocare.physiocare.dto.notaevolucion.NotaEvolucionRequest;
import com.physiocare.physiocare.dto.notaevolucion.NotaEvolucionResponse;
import com.physiocare.physiocare.model.NotaEvolucion;
import com.physiocare.physiocare.security.UsuarioPrincipal;
import com.physiocare.physiocare.service.NotaEvolucionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notas-evolucion")
@RequiredArgsConstructor
public class NotaEvolucionController {

     private final NotaEvolucionService notaEvolucionService;

     @PostMapping
     @PreAuthorize("hasRole('FISIOTERAPEUTA')")
     public ResponseEntity<NotaEvolucionResponse> crearNota(
             @Valid @RequestBody NotaEvolucionRequest request,
             @AuthenticationPrincipal UsuarioPrincipal principal) {

          // idUsuario del principal == idFisioterapeuta, gracias a @MapsId.
          NotaEvolucion nota = notaEvolucionService.crearNota(
                  request.getIdExpediente(),
                  principal.getIdUsuario(),
                  request.getSubjetivo(),
                  request.getObjetivo(),
                  request.getPlanTratamiento()
          );

          return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(nota));
     }

     @GetMapping("/expediente/{idExpediente}")
     @PreAuthorize("hasRole('ADMIN') or (hasRole('FISIOTERAPEUTA') and @expedienteSecurity.esFisioterapeutaAsignado(#idExpediente, principal.username))")
     public ResponseEntity<Page<NotaEvolucionResponse>> obtenerNotasPorExpediente(
             @PathVariable Long idExpediente,
             Pageable pageable) {
         Page<NotaEvolucionResponse> response = notaEvolucionService
                 .obtenerNotasPorExpediente(idExpediente, pageable)
                 .map(this::toResponse);
         return ResponseEntity.ok(response);
     }

     private NotaEvolucionResponse toResponse(NotaEvolucion nota) {
         return NotaEvolucionResponse.builder()
                 .idNota(nota.getIdNota())
                 .idExpediente(nota.getExpediente().getIdExpediente())
                 .idFisioterapeuta(nota.getFisioterapeuta().getIdUsuario())
                 .nombreFisioterapeuta(nota.getFisioterapeuta().getNombreCompleto())
                 .subjetivo(nota.getSubjetivo())
                 .objetivo(nota.getObjetivo())
                 .planTratamiento(nota.getPlanTratamiento())
                 .fecha(nota.getFecha())
                 .build();
     }
}