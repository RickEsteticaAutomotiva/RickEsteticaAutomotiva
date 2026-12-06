package com.automotiva.estetica.rick.application.assembler;

import com.automotiva.estetica.rick.application.dto.response.CampoExtraidoResponse;
import com.automotiva.estetica.rick.application.dto.response.ImportarAgendamentoResponse;
import com.automotiva.estetica.rick.application.dto.response.ServicoImportacaoResponse;
import com.automotiva.estetica.rick.application.mapper.PessoaDTOMapper;
import com.automotiva.estetica.rick.application.mapper.ServicoDTOMapper;
import com.automotiva.estetica.rick.application.mapper.VeiculoDTOMapper;
import com.automotiva.estetica.rick.domain.entity.CampoExtraido;
import com.automotiva.estetica.rick.domain.entity.CandidatosAgendamento;
import com.automotiva.estetica.rick.domain.entity.DadosAgendamentoExtraido;
import com.automotiva.estetica.rick.domain.entity.ServicoAgendamentoExtraido;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ImportacaoAgendamentoResponseAssembler {

    private final PessoaDTOMapper pessoaDTOMapper;
    private final VeiculoDTOMapper veiculoDTOMapper;
    private final ServicoDTOMapper servicoDTOMapper;

    public ImportarAgendamentoResponse toResponse(DadosAgendamentoExtraido dados, CandidatosAgendamento candidatos) {
        return ImportarAgendamentoResponse.builder().nomeCliente(toCampoResponse(dados.getNomeCliente()))
                .telefoneCliente(toCampoResponse(dados.getTelefoneCliente()))
                .placaVeiculo(toCampoResponse(dados.getPlacaVeiculo()))
                .modeloVeiculo(toCampoResponse(dados.getModeloVeiculo()))
                .marcaVeiculo(toCampoResponse(dados.getMarcaVeiculo())).anoVeiculo(toCampoResponse(dados.getAnoVeiculo()))
                .descricaoServico(toCampoResponse(dados.getDescricaoServico())).data(toCampoResponse(dados.getData()))
                .horario(toCampoResponse(dados.getHorario())).valor(toCampoResponse(dados.getValor()))
                .servicos(montarServicos(dados, candidatos))
                .observacoesLivres(dados.getObservacoesLivres())
                .candidatosPessoa(candidatos.getPessoas().stream().map(pessoaDTOMapper::toResponse).toList())
                .candidatosVeiculo(candidatos.getVeiculos().stream().map(veiculoDTOMapper::toResponse).toList())
                .candidatosServico(candidatos.getServicos().stream().map(servicoDTOMapper::toResponse).toList())
                .build();
    }

    private List<ServicoImportacaoResponse> montarServicos(DadosAgendamentoExtraido dados,
            CandidatosAgendamento candidatos) {
        List<ServicoAgendamentoExtraido> dadosServicos = dados.getServicos();
        final List<ServicoAgendamentoExtraido> extraidos;
        if (dadosServicos == null || dadosServicos.isEmpty()) {
            if (dados.getDescricaoServico() == null || dados.getDescricaoServico().getValor() == null) return List.of();
            extraidos = List.of(ServicoAgendamentoExtraido.builder().descricao(dados.getDescricaoServico())
                    .valor(dados.getValor()).build());
        } else {
            extraidos = dadosServicos;
        }
        List<List<com.automotiva.estetica.rick.domain.entity.Servico>> grupos = candidatos.getCandidatosPorServico();
        return java.util.stream.IntStream.range(0, extraidos.size()).mapToObj(index -> {
            var extraido = extraidos.get(index);
            List<com.automotiva.estetica.rick.domain.entity.Servico> itens = grupos != null && index < grupos.size()
                    ? grupos.get(index) : List.of();
            return ServicoImportacaoResponse.builder().descricao(toCampoResponse(extraido.getDescricao()))
                    .valor(toCampoResponse(extraido.getValor()))
                    .candidatos(itens.stream().map(servicoDTOMapper::toResponse).toList()).build();
        }).toList();
    }

    private <T> CampoExtraidoResponse<T> toCampoResponse(CampoExtraido<T> campo) {
        if (campo == null) {
            return CampoExtraidoResponse.<T>builder().valor(null).confianca(null).build();
        }
        return CampoExtraidoResponse.<T>builder().valor(campo.getValor()).confianca(campo.getConfianca()).build();
    }
}
