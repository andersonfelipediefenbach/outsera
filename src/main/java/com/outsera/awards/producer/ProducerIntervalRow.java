package com.outsera.awards.producer;

/**
 * Linha de {@link ProducerRepository#findMinAndMaxIntervals()}: um par de vitórias vizinhas cujo
 * intervalo é o mínimo, o máximo ou os dois. Projeção interna, fora do contrato da API.
 */
public interface ProducerIntervalRow {

    String getProducer();

    int getWinInterval();

    int getPreviousWin();

    int getFollowingWin();

    boolean getIsMin();

    boolean getIsMax();

    default ProducerInterval toInterval() {
        return new ProducerInterval(getProducer(), getWinInterval(), getPreviousWin(), getFollowingWin());
    }
}
