package com.mrtabito.mipaguitov1.compartido.configuracion;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

// "Hoy" y "ahora" salen de este reloj en hora de Lima, nunca de la zona horaria del servidor
@Configuration
public class RelojConfig {

    @Bean
    Clock reloj(@Value("${mipaguito.zona-horaria}") String zona) {
        return Clock.system(ZoneId.of(zona));
    }
}
