package com.outsera.awards.producer;

import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Intervalos entre vitórias vizinhas de cada produtor (FR-011 a FR-016, research R6). O cálculo é feito
 * pelo banco, numa única consulta ({@link ProducerRepository#findMinAndMaxIntervals()}). Aqui ficam só a
 * montagem da resposta e a ordem dos empatados (FR-015). O resultado vem só dos dados carregados, sem
 * nenhum valor fixo (FR-016a).
 *
 * <p>O resultado é guardado entre as leituras e invalidado a cada gravação, com consistência imediata
 * ({@link ProducerIntervalsCache}). Só uma leitura sem resultado válido abre a transação e consulta o
 * banco.
 */
@Service
public class ProducerIntervalService {

    /**
     * Ordem de {@code min} e {@code max}: {@code previousWin} crescente e depois o nome por code point
     * (FR-015). Fica em Java porque a ordenação de texto do banco depende da collation.
     */
    private static final Comparator<ProducerInterval> ORDER = Comparator
            .comparingInt(ProducerInterval::previousWin)
            .thenComparing(ProducerInterval::producer);

    private final ProducerRepository producers;
    private final ProducerIntervalsCache cache;
    private final TransactionTemplate readOnly;

    public ProducerIntervalService(ProducerRepository producers, ProducerIntervalsCache cache,
            PlatformTransactionManager transactionManager) {
        this.producers = producers;
        this.cache = cache;
        this.readOnly = new TransactionTemplate(transactionManager);
        this.readOnly.setReadOnly(true);
    }

    public ProducerIntervalsResponse intervals() {
        return cache.get(() -> readOnly.execute(status -> compute()));
    }

    private ProducerIntervalsResponse compute() {
        List<ProducerIntervalRow> rows = producers.findMinAndMaxIntervals();
        return new ProducerIntervalsResponse(
                rows.stream().filter(ProducerIntervalRow::getIsMin).map(ProducerIntervalRow::toInterval)
                        .sorted(ORDER).toList(),
                rows.stream().filter(ProducerIntervalRow::getIsMax).map(ProducerIntervalRow::toInterval)
                        .sorted(ORDER).toList());
    }
}
