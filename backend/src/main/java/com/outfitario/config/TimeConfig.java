package com.outfitario.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/** Un Clock inyectable permite fijar la hora en los tests. */
@Configuration
public class TimeConfig {

    /** Zona de los usuarios para calcular «hoy» (la app se lanza en España; la BD guarda todo en UTC). */
    public static final ZoneId USER_ZONE = ZoneId.of("Europe/Madrid");

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
