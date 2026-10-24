package com.mrtabito.mipaguitov1.compartido.seguridad;

import com.mrtabito.mipaguitov1.compartido.errores.ErrorNegocio;
import com.mrtabito.mipaguitov1.compartido.errores.RespuestaError;
import com.mrtabito.mipaguitov1.negocios.aplicacion.AccesoNegocioService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

// Sin sesiones: cada petición lleva su token. Los roles se aplican con @PreAuthorize en cada controlador
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class ConfiguracionSeguridad {

    @Bean
    SecurityFilterChain cadenaSeguridad(HttpSecurity http, JwtService jwt, AccesoNegocioService acceso, @Qualifier("fuentesCors") CorsConfigurationSource corsConfigurationSource)
            throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/auth/login", "/auth/refresh").permitAll()
                        .requestMatchers(HttpMethod.POST, "/ingesta/pagos").permitAll()
                        .requestMatchers("/docs/**", "/v3/api-docs/**", "/swagger-ui/**", "/error").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(errores -> errores
                        .authenticationEntryPoint((request, response, ex) -> {
                            if (request.getAttribute(FiltroAutenticacion.ATRIBUTO_ERROR) instanceof ErrorNegocio error) {
                                RespuestaError.escribir(response, error.estado(), error.codigo(), error.getMessage());
                            } else {
                                RespuestaError.escribir(response, HttpStatus.UNAUTHORIZED, null,
                                        "Debes iniciar sesión.");
                            }
                        })
                        .accessDeniedHandler((request, response, ex) ->
                                RespuestaError.escribir(response, HttpStatus.FORBIDDEN, null,
                                        "Tu rol no tiene permiso para esta acción.")))
                .addFilterBefore(new FiltroAutenticacion(jwt, acceso), UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    PasswordEncoder codificadorContrasenas() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    CorsConfigurationSource fuentesCors(@Value("${mipaguito.cors.origenes}") String origenes) {
        CorsConfiguration config = new CorsConfiguration();
        var origenesList = List.of(origenes.split(",")).stream()
                .map(String::trim)
                .toList();
        config.setAllowedOrigins(origenesList);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        // La cookie del refresh necesita credenciales
        config.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource fuente = new UrlBasedCorsConfigurationSource();
        fuente.registerCorsConfiguration("/**", config);
        return fuente;
    }
}
