package com.guardia.backend.config;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import java.io.IOException;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http.authorizeHttpRequests(auth -> auth

                // Reenvío interno de Spring a /error: sin esto, un 404 o un 500
                // llegarían al cliente como 403
                .dispatcherTypeMatchers(DispatcherType.ERROR)
                .permitAll()

                .requestMatchers("/api/admin/**")
                .hasRole("ADMIN")

                .requestMatchers("/api/profesor/**")
                .hasRole("PROFESOR")

                .requestMatchers("/api/**")
                .authenticated()

                .anyRequest()
                .denyAll()
        );

        // 401 y 403 con el mismo formato que el resto de errores de la API.
        // El 401 sirve tanto sin credenciales como con una contraseña mala.
        http.httpBasic(basic -> basic.authenticationEntryPoint(
                (peticion, respuesta, error) -> noAutenticado(respuesta)));

        http.exceptionHandling(excepciones -> excepciones
                .authenticationEntryPoint(
                        (peticion, respuesta, error) -> noAutenticado(respuesta))
                .accessDeniedHandler(
                        (peticion, respuesta, error) -> responder(respuesta,
                                HttpServletResponse.SC_FORBIDDEN,
                                "No tienes permiso para hacer esto")));

        // Sin sesión ni cookies, CSRF no aplica
        http.csrf(csrf -> csrf.disable());

        http.sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS));

        return http.build();
    }

    private void noAutenticado(HttpServletResponse respuesta) throws IOException {
        // Indica al cliente que se entra con HTTP Basic, como hace Spring por defecto
        respuesta.setHeader("WWW-Authenticate", "Basic realm=\"guardIA\"");
        responder(respuesta, HttpServletResponse.SC_UNAUTHORIZED,
                "Usuario o contraseña incorrectos");
    }

    // Escribe {"mensaje": "..."} a mano: los mensajes son fijos y sin comillas
    private void responder(HttpServletResponse respuesta, int codigo,
                           String mensaje) throws IOException {

        respuesta.setStatus(codigo);
        respuesta.setContentType("application/json");
        respuesta.setCharacterEncoding("UTF-8");
        respuesta.getWriter().write("{\"mensaje\":\"" + mensaje + "\"}");
    }
}
