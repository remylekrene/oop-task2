package poker.stats;

public record StrategyStats(String strategy, long handsPlayed, long potsWon, double winShare,
                            long profit, double bbPer100) {
}
