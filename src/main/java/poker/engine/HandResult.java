package poker.engine;

import java.util.Map;

/** итог раздачи */
public record HandResult(int handNumber, int pot, boolean showdown, Map<String, Integer> winnings) {

    public HandResult {
        winnings = Map.copyOf(winnings);
    }
}
