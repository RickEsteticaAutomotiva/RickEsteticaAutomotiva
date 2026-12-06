package com.automotiva.estetica.rick.domain.usecase;

import com.automotiva.estetica.rick.domain.entity.CandidatosAgendamento;
import com.automotiva.estetica.rick.domain.entity.DadosAgendamentoExtraido;
import com.automotiva.estetica.rick.domain.entity.Pessoa;
import com.automotiva.estetica.rick.domain.entity.Servico;
import com.automotiva.estetica.rick.domain.entity.ServicoAgendamentoExtraido;
import com.automotiva.estetica.rick.domain.entity.Veiculo;
import com.automotiva.estetica.rick.domain.gateway.PessoaGateway;
import com.automotiva.estetica.rick.domain.gateway.ServicoGateway;
import com.automotiva.estetica.rick.domain.gateway.VeiculoGateway;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.Locale;
import java.text.Normalizer;
import java.util.Comparator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

/**
 * A partir dos dados extraídos de uma imagem, busca candidatos reais já
 * cadastrados no sistema (cliente, veículo, serviço) para o gerente
 * confirmar/escolher na tela de revisão. Nunca cria nada — apenas busca.
 */
@Service
@RequiredArgsConstructor
public class BuscarCandidatosAgendamentoUseCase {

    private static final int LIMITE_CANDIDATOS = 10;

    private final PessoaGateway pessoaGateway;
    private final VeiculoGateway veiculoGateway;
    private final ServicoGateway servicoGateway;

    public CandidatosAgendamento execute(DadosAgendamentoExtraido dados) {
        List<Pessoa> pessoas = buscarPessoas(dados);

        LinkedHashMap<Long, Veiculo> veiculosEncontrados = new LinkedHashMap<>();
        for (String termo : termosBuscaVeiculo(dados)) {
            veiculoGateway.buscarPorTermo(termo).forEach(veiculo -> veiculosEncontrados.putIfAbsent(veiculo.getId(), veiculo));
        }
        List<Veiculo> veiculos = List.copyOf(veiculosEncontrados.values());

        List<ServicoAgendamentoExtraido> servicosExtraidos = dados.getServicos() == null
                ? List.of() : dados.getServicos();
        if (servicosExtraidos.isEmpty() && dados.getDescricaoServico() != null
                && dados.getDescricaoServico().getValor() != null) {
            servicosExtraidos = List.of(ServicoAgendamentoExtraido.builder()
                    .descricao(dados.getDescricaoServico()).valor(dados.getValor()).build());
        }
        List<List<Servico>> candidatosPorServico = new ArrayList<>();
        LinkedHashMap<Long, Servico> servicosUnicos = new LinkedHashMap<>();
        for (ServicoAgendamentoExtraido extraido : servicosExtraidos) {
            String descricao = extraido.getDescricao() == null ? null : extraido.getDescricao().getValor();
            LinkedHashMap<Long, Servico> correspondencias = new LinkedHashMap<>();
            if (descricao != null) {
                List<String> termos = new ArrayList<>();
                termos.add(descricao);
                for (String token : descricao.split("[^\\p{L}\\p{N}]+")) {
                    String normalizado = token.toLowerCase(Locale.ROOT);
                    if (normalizado.length() >= 3 && !List.of("para", "com", "das", "dos", "de").contains(normalizado)) {
                        termos.add(token);
                        if (normalizado.length() >= 6) termos.add(token.substring(0, 5));
                    }
                }
                for (String termo : termos) {
                    List<Servico> encontrados = servicoGateway.buscarTodos(termo, PageRequest.of(0, LIMITE_CANDIDATOS))
                            .getContent();
                    if (!encontrados.isEmpty()) {
                        encontrados.forEach(servico -> correspondencias.putIfAbsent(servico.getId(), servico));
                        break;
                    }
                }
            }
            List<Servico> lista = List.copyOf(correspondencias.values());
            candidatosPorServico.add(lista);
            lista.forEach(servico -> servicosUnicos.putIfAbsent(servico.getId(), servico));
        }

        return CandidatosAgendamento.builder().pessoas(pessoas).veiculos(veiculos)
                .servicos(List.copyOf(servicosUnicos.values())).candidatosPorServico(candidatosPorServico).build();
    }

    private List<Pessoa> buscarPessoas(DadosAgendamentoExtraido dados) {
        String nome = dados.getNomeCliente() == null ? null : dados.getNomeCliente().getValor();
        if (nome == null || nome.isBlank()) return List.of();
        LinkedHashMap<Long, Pessoa> candidatos = new LinkedHashMap<>();
        List<String> termos = new ArrayList<>();
        termos.add(nome);
        for (String parte : nome.split("[^\\p{L}\\p{N}]+")) {
            String palavra = normalizar(parte);
            if (palavra.length() >= 2 && !List.of("da", "de", "do", "das", "dos", "e").contains(palavra)) {
                termos.add(parte);
                if (palavra.length() >= 4) termos.add(parte.substring(0, 3));
            }
        }
        for (String termo : termos) {
            pessoaGateway.buscarTodos(termo, PageRequest.of(0, LIMITE_CANDIDATOS)).getContent()
                    .forEach(pessoa -> candidatos.putIfAbsent(pessoa.getId(), pessoa));
        }
        if (candidatos.isEmpty()) {
            for (String palavra : palavras(nome)) {
                for (int indice = 0; indice < palavra.length() - 1; indice++) {
                    char[] caracteres = palavra.toCharArray();
                    char temporario = caracteres[indice];
                    caracteres[indice] = caracteres[indice + 1];
                    caracteres[indice + 1] = temporario;
                    pessoaGateway.buscarTodos(new String(caracteres), PageRequest.of(0, LIMITE_CANDIDATOS))
                            .getContent().forEach(pessoa -> candidatos.putIfAbsent(pessoa.getId(), pessoa));
                    if (!candidatos.isEmpty()) break;
                }
                if (!candidatos.isEmpty()) break;
            }
        }
        List<String> palavrasBusca = palavras(nome);
        return candidatos.values().stream()
                .sorted(Comparator.comparingDouble((Pessoa pessoa) -> similaridade(palavrasBusca, palavras(pessoa.getNome())))
                        .reversed())
                .limit(LIMITE_CANDIDATOS).toList();
    }

    private List<String> palavras(String texto) {
        return List.of(normalizar(texto).split("[^a-z0-9]+" )).stream()
                .filter(palavra -> palavra.length() >= 2 && !List.of("da", "de", "do", "das", "dos", "e").contains(palavra))
                .toList();
    }

    private String normalizar(String texto) {
        return Normalizer.normalize(texto == null ? "" : texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
    }

    private double similaridade(List<String> consulta, List<String> nome) {
        if (consulta.isEmpty() || nome.isEmpty()) return 0;
        double total = 0;
        for (String palavraBusca : consulta) {
            double melhor = 0;
            for (String palavraNome : nome) {
                if (palavraBusca.equals(palavraNome)) melhor = 1;
                else if (palavraNome.contains(palavraBusca) || palavraBusca.contains(palavraNome)) {
                    melhor = Math.max(melhor, (double) Math.min(palavraBusca.length(), palavraNome.length())
                            / Math.max(palavraBusca.length(), palavraNome.length()));
                } else if (Math.max(palavraBusca.length(), palavraNome.length()) >= 4) {
                    int distancia = distanciaEdicao(palavraBusca, palavraNome);
                    int limite = Math.max(palavraBusca.length(), palavraNome.length()) >= 8 ? 2 : 1;
                    if (distancia <= limite) {
                        melhor = Math.max(melhor, 1.0 - (double) distancia
                                / Math.max(palavraBusca.length(), palavraNome.length()));
                    }
                }
            }
            total += melhor;
        }
        return total / consulta.size();
    }

    private int distanciaEdicao(String a, String b) {
        int[] anterior = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) anterior[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            int[] atual = new int[b.length() + 1];
            atual[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int custo = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                atual[j] = Math.min(Math.min(atual[j - 1] + 1, anterior[j] + 1), anterior[j - 1] + custo);
            }
            anterior = atual;
        }
        return anterior[b.length()];
    }

    /**
     * Placa é o identificador mais confiável de veículo; na ausência dela, cai
     * para o modelo.
     */
    private List<String> termosBuscaVeiculo(DadosAgendamentoExtraido dados) {
        List<String> termos = new ArrayList<>();
        if (dados.getPlacaVeiculo() != null && dados.getPlacaVeiculo().getValor() != null) {
            termos.add(dados.getPlacaVeiculo().getValor());
        }
        if (dados.getModeloVeiculo() != null && dados.getModeloVeiculo().getValor() != null) {
            termos.add(dados.getModeloVeiculo().getValor());
        }
        if (dados.getMarcaVeiculo() != null && dados.getMarcaVeiculo().getValor() != null) {
            termos.add(dados.getMarcaVeiculo().getValor());
        }
        return termos.stream().distinct().toList();
    }
}
