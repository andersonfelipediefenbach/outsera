package com.outsera.awards.producer;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ProducerRepository extends JpaRepository<Producer, Long> {

    /** Busca pelo nome exato, diferenciando maiúsculas (FR-008). */
    Optional<Producer> findByName(String name);

    /**
     * Os intervalos de {@code min} e {@code max}, calculados numa única consulta (FR-011 a FR-014; research
     * R6, revista em 2026-12-01).
     *
     * <ul>
     *   <li>{@code wins}: uma linha por produtor de cada filme vencedor, com o ano da vitória anterior do
     *       mesmo produtor ({@code LAG}). Dois filmes no mesmo ano dão intervalo 0 (FR-013).</li>
     *   <li>{@code pairs}: só os pares de vitórias vizinhas (FR-012), com o menor e o maior intervalo de
     *       todos os pares ({@code MIN} e {@code MAX} sobre a janela inteira).</li>
     *   <li>Resultado: só os pares iguais ao mínimo ou ao máximo, com todos os empatados (FR-014), marcados
     *       com a lista a que pertencem. Um par pode estar nas duas, quando só há um valor de intervalo.</li>
     * </ul>
     *
     * <p>A ordem dos empatados não vem do banco: a ordenação de texto do PostgreSQL depende da collation,
     * e a FR-015 pede ordem por code point. O serviço ordena a lista pequena devolvida aqui. SQL do padrão,
     * portável entre H2 e PostgreSQL ({@code interval} é palavra reservada, daí {@code win_interval}).
     */
    @Query(nativeQuery = true, value = """
            WITH wins AS (
                SELECT p.name AS producer,
                       m.release_year AS following_win,
                       LAG(m.release_year) OVER (PARTITION BY p.id ORDER BY m.release_year) AS previous_win
                FROM movie m
                JOIN movie_producer mp ON mp.movie_id = m.id
                JOIN producer p ON p.id = mp.producer_id
                WHERE m.winner = TRUE
            ),
            pairs AS (
                SELECT producer,
                       following_win - previous_win AS win_interval,
                       previous_win,
                       following_win,
                       MIN(following_win - previous_win) OVER () AS min_interval,
                       MAX(following_win - previous_win) OVER () AS max_interval
                FROM wins
                WHERE previous_win IS NOT NULL
            )
            SELECT producer AS producer,
                   win_interval AS winInterval,
                   previous_win AS previousWin,
                   following_win AS followingWin,
                   CASE WHEN win_interval = min_interval THEN TRUE ELSE FALSE END AS isMin,
                   CASE WHEN win_interval = max_interval THEN TRUE ELSE FALSE END AS isMax
            FROM pairs
            WHERE win_interval = min_interval OR win_interval = max_interval""")
    List<ProducerIntervalRow> findMinAndMaxIntervals();
}
