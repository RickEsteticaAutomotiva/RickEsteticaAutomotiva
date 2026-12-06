package com.automotiva.estetica.rick.domain.entity;

import java.math.BigDecimal;

public record FaturamentoConcluidoResumo(BigDecimal faturamentoAtual, BigDecimal variacaoPercentual,
        boolean comparacaoDisponivel) {
}
