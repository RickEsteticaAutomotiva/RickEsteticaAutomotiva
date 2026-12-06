package com.automotiva.estetica.rick.domain.gateway;

import java.util.List;

public interface DashboardInsightsGateway {

    List<String> gerarInsights(String dadosDashboard);
}
