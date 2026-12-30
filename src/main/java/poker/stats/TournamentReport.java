package poker.stats;

import java.util.List;

/** итоговый отчет турнира */
public record TournamentReport(int tables, long hands, double averagePot, int maxPot, double showdownRate,
                               List<StrategyStats> strategies) {

    public TournamentReport {
        strategies = List.copyOf(strategies);
    }
}
