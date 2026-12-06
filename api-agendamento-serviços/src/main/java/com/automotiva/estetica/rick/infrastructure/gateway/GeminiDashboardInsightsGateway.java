package com.automotiva.estetica.rick.infrastructure.gateway;

import com.automotiva.estetica.rick.domain.exception.IntegracaoException;
import com.automotiva.estetica.rick.domain.gateway.DashboardInsightsGateway;
import com.automotiva.estetica.rick.infrastructure.config.GeminiProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Slf4j
@Component
public class GeminiDashboardInsightsGateway implements DashboardInsightsGateway {

    private static final String INSTRUCAO = "Você ajuda o gerente de uma estética automotiva a decidir o que fazer. "
            + "Quando houver dados, escreva exatamente três dicas curtas, em português simples. Cada dica deve sugerir "
            + "uma ação prática ligada aos dados e dizer o que ela pode melhorar. Não repita números nem apenas descreva "
            + "as KPIs. Use ideias como divulgar o serviço mais procurado junto de outro serviço, agir sobre um motivo "
            + "frequente de cancelamento ou testar uma ação para melhorar um resultado em queda. Só use sinais que "
            + "aparecem nos dados; não invente causas, clientes, horários ou resultados garantidos. Sugira testes pequenos, "
            + "sem prometer sucesso ou recomendar desconto sem dados de margem. Cada dica deve ter no máximo 18 palavras. "
            + "Se não houver dados, retorne lista vazia. Responda somente JSON: "
            + "{\"insights\":[\"dica breve com ação\",\"dica breve com ação\",\"dica breve com ação\"]}.";

    private final RestClient restClient;
    private final GeminiProperties properties;
    private final ObjectMapper objectMapper;

    public GeminiDashboardInsightsGateway(RestClient.Builder builder, GeminiProperties properties,
            ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.restClient = builder.baseUrl(properties.getBaseUrl()).build();
    }

    @Override
    public List<String> gerarInsights(String dadosDashboard) {
        ObjectNode corpo = objectMapper.createObjectNode();
        corpo.putArray("contents").addObject().put("role", "user").putArray("parts").addObject()
                .put("text", "Dados atuais da dashboard (JSON):\n" + dadosDashboard);
        corpo.putObject("systemInstruction").putArray("parts").addObject().put("text", INSTRUCAO);
        corpo.putObject("generationConfig").put("responseMimeType", "application/json");

        try {
            JsonNode resposta = restClient.post().uri("/models/{model}:generateContent", properties.getModel())
                    .header("x-goog-api-key", properties.getApiKey()).contentType(MediaType.APPLICATION_JSON)
                    .body(corpo).retrieve().onStatus(HttpStatusCode::isError, (req, res) -> {
                        String detalhe = new String(res.getBody().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                        log.warn("Gemini retornou erro ao gerar insights: {}", detalhe);
                        throw IntegracaoException.builder()
                                .mensagem("Não foi possível gerar os insights do dashboard agora.")
                                .detalhes(detalhe).build();
                    }).body(JsonNode.class);

            String texto = resposta.path("candidates").path(0).path("content").path("parts").path(0)
                    .path("text").asText("");
            JsonNode insights = objectMapper.readTree(texto).path("insights");
            if (!insights.isArray()) {
                return List.of();
            }
            List<String> itens = objectMapper.convertValue(insights, objectMapper.getTypeFactory()
                    .constructCollectionType(List.class, String.class));
            return itens.stream().map(String::trim).filter(item -> !item.isBlank()).limit(3).toList();
        } catch (IntegracaoException e) {
            throw e;
        } catch (Exception e) {
            log.error("Falha ao gerar insights do dashboard com Gemini", e);
            throw IntegracaoException.builder().mensagem("Não foi possível gerar os insights do dashboard agora.")
                    .detalhes(e.getMessage()).build();
        }
    }
}
