package com.outfitario.integration.ai;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.messages.Base64ImageSource;
import com.anthropic.models.messages.ContentBlockParam;
import com.anthropic.models.messages.ImageBlockParam;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.StructuredMessage;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Base64;
import java.util.List;

/** Análisis con la API de Claude. Solo se crea si outfitario.ai.provider=claude. */
@Component
@ConditionalOnProperty(name = "outfitario.ai.provider", havingValue = "claude")
public class ClaudeGarmentAnalyzer implements GarmentAnalyzer {

    private static final String SYSTEM_PROMPT = """
            Eres el clasificador de prendas de Outfitario. Analiza SOLO la prenda principal de la foto.
            Usa exclusivamente los códigos del catálogo que se te facilitan. No describas personas
            ni deduzcas datos sobre quien aparezca en la imagen. Si no hay una prenda, marca notAGarment.
            """;

    private final AnthropicClient client;
    private final String model;
    private final String catalogText;

    public ClaudeGarmentAnalyzer(@Value("${ANTHROPIC_API_KEY}") String apiKey,
                                 @Value("${outfitario.ai.model}") String model,
                                 CatalogPromptProvider catalog) {
        this.client = AnthropicOkHttpClient.builder().apiKey(apiKey).build();
        this.model = model;
        this.catalogText = catalog.validCodes();
    }

    @Override
    public GarmentAnalysis analyze(byte[] jpegBytes) {
        StructuredMessageCreateParams<GarmentAnalysis> params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(4000L)
                .system(SYSTEM_PROMPT)
                .outputConfig(OutputConfig.builder().effort(OutputConfig.Effort.LOW).build())
                .outputConfig(GarmentAnalysis.class)
                .addUserMessageOfBlockParams(List.of(
                        ContentBlockParam.ofImage(ImageBlockParam.builder()
                                .source(Base64ImageSource.builder()
                                        .mediaType(Base64ImageSource.MediaType.IMAGE_JPEG)
                                        .data(Base64.getEncoder().encodeToString(jpegBytes))
                                        .build())
                                .build()),
                        ContentBlockParam.ofText("Catálogo de códigos válidos:\n" + catalogText)))
                .build();

        StructuredMessage<GarmentAnalysis> response = client.messages().create(params);

        if (response.stopReason().filter(StopReason.REFUSAL::equals).isPresent()) {
            throw new IllegalStateException("El modelo rechazó analizar la imagen");
        }
        return response.content().stream()
                .flatMap(block -> block.text().stream())
                .map(typed -> typed.text())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Respuesta sin contenido"));
    }

    @Override
    public String provider() {
        return "claude";
    }
}
