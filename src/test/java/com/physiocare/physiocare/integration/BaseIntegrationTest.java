package com.physiocare.physiocare.integration;

import com.physiocare.physiocare.model.Admin;
import com.physiocare.physiocare.model.Fisioterapeuta;
import com.physiocare.physiocare.model.Paciente;
import com.physiocare.physiocare.security.UsuarioPrincipal;
import com.physiocare.physiocare.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Clase base para tests de integración de PhysioCare.
 *
 * No usa @TestPropertySource: las credenciales de DB (y JWT_SECRET) se
 * toman de las mismas variables de entorno que usa la app real, vía
 * application.properties + la config de environmentVariables del
 * maven-surefire-plugin en el pom.xml. Nunca deben hardcodearse aquí.
 *
 * @Transactional garantiza rollback automático al final de cada @Test,
 * así que los datos de prueba nunca contaminan la base de Neon.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public abstract class BaseIntegrationTest {

     @Autowired
     protected MockMvc mockMvc;

     @Autowired
     protected AuthService authService;

     protected Authentication autenticarComo(Paciente paciente) {
         return tokenDesde(paciente.getUsuario());
     }

     protected Authentication autenticarComo(Fisioterapeuta fisioterapeuta) {
         return tokenDesde(fisioterapeuta.getUsuario());
     }

     protected Authentication autenticarComo(Admin admin) {
         return tokenDesde(admin.getUsuario());
     }

     private Authentication tokenDesde(com.physiocare.physiocare.model.Usuario usuario) {
         UsuarioPrincipal principal = new UsuarioPrincipal(usuario);
         return new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
     }

     /**
      * Sufijo único para usernames en tests que NO pasan por RegisterRequest
      * (es decir, llamadas directas a AuthService/PacienteService). Si en el
      * futuro se prueba el endpoint público /api/auth/registro, usar un
      * sufijo corto en su lugar para no exceder el límite de 20 caracteres.
      */
     protected String sufijoUnico() {
         return String.valueOf(System.nanoTime());
     }
}