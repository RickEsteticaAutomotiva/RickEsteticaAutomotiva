package com.automotiva.estetica.rick.domain.usecase;

import com.automotiva.estetica.rick.domain.entity.FaturamentoPeriodoResumo;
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
public class BuscarFaturamentoPeriodoUseCase {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final ZoneId ZONE_ID_SAO_PAULO = ZoneId.of("America/Sao_Paulo");

    private final DashboardGateway dashboardGateway;

    public List<FaturamentoPeriodoResumo> execute() {
        LocalDate hoje = LocalDate.now(ZONE_ID_SAO_PAULO);
        LocalDateTime inicio = hoje.minusDays(29).atStartOfDay();
        LocalDateTime fim = hoje.plusDays(1).atStartOfDay();

        return dashboardGateway.buscarFaturamentoPorDia(inicio, fim).stream()
                .map(dto -> new FaturamentoPeriodoResumo(dto.dia(), defaultValor(dto.totalDia()))).toList();
    }

    private BigDecimal defaultValor(BigDecimal valor) {
        return valor == null ? ZERO : valor;
    }
}
