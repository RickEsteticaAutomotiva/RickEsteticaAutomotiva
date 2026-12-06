package com.automotiva.estetica.rick.application.dto.response;

import java.math.BigDecimal;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServicoImportacaoResponse {
    private CampoExtraidoResponse<String> descricao;
    private CampoExtraidoResponse<BigDecimal> valor;
    private List<ServicoResponse> candidatos;
}
