package com.outfitario.integration.ai;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Modo gratuito (por defecto): no llama a ninguna IA; los colores se detectan localmente. */
@Component
@ConditionalOnProperty(name = "outfitario.ai.provider", havingValue = "manual", matchIfMissing = true)
public class ManualGarmentAnalyzer implements GarmentAnalyzer {

    @Override
    public GarmentAnalysis analyze(byte[] jpegBytes) {
        return GarmentAnalysis.empty();
    }

    @Override
    public String provider() {
        return "manual";
    }
}
