package poker.stats;

/** статистика по одной стратегии */
public record StrategyStats(String strategy, long handsPlayed, long potsWon, double winShare,
                            long profit, double bbPer100) {
}
