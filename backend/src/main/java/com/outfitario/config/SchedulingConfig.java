package com.outfitario.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Activa las tareas programadas (limpieza nocturna de datos caducados). */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
