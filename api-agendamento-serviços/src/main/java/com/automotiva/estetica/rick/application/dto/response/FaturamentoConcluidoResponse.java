package com.automotiva.estetica.rick.application.dto.response;

import java.math.BigDecimal;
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
public class FaturamentoConcluidoResponse {

    private BigDecimal faturamentoAtual;
    private BigDecimal variacaoPercentual;
    private boolean comparacaoDisponivel;
}
