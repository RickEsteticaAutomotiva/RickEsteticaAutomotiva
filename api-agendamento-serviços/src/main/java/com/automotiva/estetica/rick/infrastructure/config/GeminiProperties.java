package com.automotiva.estetica.rick.infrastructure.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Propriedades de integração com a Gemini Generative Language API, carregadas
 * do arquivo application-{profile}.properties.
 */
@Data
@Component
@ConfigurationProperties(prefix = "gemini")
public class GeminiProperties {

    /**
     * URL base da API Gemini.
     */
    private String baseUrl = "https://generativelanguage.googleapis.com/v1beta";

    /**
     * Modelo Gemini utilizado para extração de dados de agendamento.
     */
    private String model = "gemini-2.0-flash";

    /**
     * Chave de API — obrigatória via variável de ambiente GEMINI_API_KEY.
     */
    private String apiKey;
}
