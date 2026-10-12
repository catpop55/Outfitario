package com.outfitario.integration.ai;

/**
 * Puerto de análisis de prendas. El resto de la aplicación solo conoce esta interfaz:
 * cambiar de proveedor (o trabajar gratis en modo manual) no obliga a tocar los servicios.
 */
public interface GarmentAnalyzer {

    GarmentAnalysis analyze(byte[] jpegBytes);

    /** Nombre del proveedor, para el registro de costes en ai_requests. */
    String provider();
}
