package com.automotiva.estetica.rick.domain.usecase;

import com.automotiva.estetica.rick.domain.entity.FaturamentoConcluidoResumo;
import com.automotiva.estetica.rick.domain.entity.FaturamentoDiarioResumo;
import com.automotiva.estetica.rick.domain.entity.VariacaoPercentual;
import com.automotiva.estetica.rick.domain.gateway.DashboardGateway;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BuscarFaturamentoConcluidoUseCase {

    private static final ZoneId ZONE_ID_SAO_PAULO = ZoneId.of("America/Sao_Paulo");
    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final int DIAS_PERIODO = 30;

    private final DashboardGateway dashboardGateway;

    public FaturamentoConcluidoResumo execute() {
        LocalDate hoje = LocalDate.now(ZONE_ID_SAO_PAULO);
        LocalDate atualInicio = hoje.minusDays(DIAS_PERIODO - 1L);
        LocalDate anteriorInicio = atualInicio.minusDays(DIAS_PERIODO);

        BigDecimal faturamentoAtual = somarFaturamento(atualInicio.atStartOfDay(), hoje.plusDays(1).atStartOfDay());
        BigDecimal faturamentoAnterior = somarFaturamento(anteriorInicio.atStartOfDay(), atualInicio.atStartOfDay());
        boolean comparacaoDisponivel = faturamentoAnterior.signum() > 0;

        return new FaturamentoConcluidoResumo(faturamentoAtual,
                VariacaoPercentual.calcular(faturamentoAtual, faturamentoAnterior), comparacaoDisponivel);
    }

    private BigDecimal somarFaturamento(LocalDateTime inicio, LocalDateTime fim) {
        List<FaturamentoDiarioResumo> dias = dashboardGateway.buscarFaturamentoPorDia(inicio, fim);
        return dias.stream().map(FaturamentoDiarioResumo::totalDia).filter(valor -> valor != null)
                .reduce(ZERO, BigDecimal::add);
    }
}
