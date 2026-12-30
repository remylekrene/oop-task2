package poker.stats;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import poker.engine.HandResult;
import poker.save.SeatConfig;
import poker.save.TableConfig;

/** считает статистику по итогам столов */
public final class StatsCalculator {

    private StatsCalculator() {
    }

    private record PlayerRow(String strategy, long hands, long potsWon, long profit, int bigBlind) {
    }

    /** собрать отчет по всем столам */
    public static TournamentReport report(List<TableRun> runs) {
        List<HandResult> all = runs.stream().flatMap(r -> r.results().stream()).toList();
        double avgPot = all.stream().mapToInt(HandResult::pot).average().orElse(0);
        int maxPot = all.stream().mapToInt(HandResult::pot).max().orElse(0);
        double showdownRate = all.isEmpty() ? 0 : (double) all.stream().filter(HandResult::showdown).count() / all.size();

        Map<String, List<PlayerRow>> byStrategy = runs.stream()
                .flatMap(run -> run.config().seats().stream().map(seat -> row(run, seat)))
                .collect(Collectors.groupingBy(PlayerRow::strategy));

        List<StrategyStats> strategies = byStrategy.entrySet().stream()
                .map(e -> summarize(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingDouble(StrategyStats::bbPer100).reversed()
                        .thenComparing(StrategyStats::strategy))
                .toList();
        return new TournamentReport(runs.size(), all.size(), avgPot, maxPot, showdownRate, strategies);
    }

    private static PlayerRow row(TableRun run, SeatConfig seat) {
        TableConfig cfg = run.config();
        long won = run.results().stream().filter(r -> r.winnings().containsKey(seat.name())).count();
        int rebuys = run.rebuys().getOrDefault(seat.name(), 0);
        long profit = (long) run.finalStacks().get(seat.name()) - seat.chips() - (long) rebuys * cfg.rebuyStack();
        return new PlayerRow(seat.strategy(), run.results().size(), won, profit, cfg.bigBlind());
    }

    private static StrategyStats summarize(String strategy, List<PlayerRow> rows) {
        long hands = rows.stream().mapToLong(PlayerRow::hands).sum();
        long won = rows.stream().mapToLong(PlayerRow::potsWon).sum();
        long profit = rows.stream().mapToLong(PlayerRow::profit).sum();
        double profitInBb = rows.stream().mapToDouble(r -> (double) r.profit() / r.bigBlind()).sum();
        double share = hands == 0 ? 0 : (double) won / hands;
        double bb100 = hands == 0 ? 0 : profitInBb / hands * 100;
        return new StrategyStats(strategy, hands, won, share, profit, bb100);
    }

    /** сколько банков выиграл каждый игрок */
    public static Map<String, Long> potsWonByPlayer(List<HandResult> results) {
        return results.stream()
                .flatMap(r -> r.winnings().keySet().stream())
                .collect(Collectors.groupingBy(name -> name, Collectors.counting()));
    }
}
