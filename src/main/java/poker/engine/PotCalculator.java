package poker.engine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** считает главный и побочные банки */
public final class PotCalculator {

    private PotCalculator() {
    }

    /** разложить ставки по банкам, фишки сфолдивших остаются */
    public static List<Pot> calculate(List<Player> players) {
        Map<Player, Integer> left = new HashMap<>();
        for (Player p : players) {
            left.put(p, p.getTotalBet());
        }
        List<Pot> pots = new ArrayList<>();
        while (true) {

            int level = Integer.MAX_VALUE;
            for (Player p : players) {
                if (!p.isFolded() && left.get(p) > 0) {
                    level = Math.min(level, left.get(p));
                }
            }
            if (level == Integer.MAX_VALUE) {
                break;
            }
            int amount = 0;
            List<Player> eligible = new ArrayList<>();
            for (Player p : players) {
                int part = Math.min(left.get(p), level);
                amount += part;
                left.put(p, left.get(p) - part);
                if (!p.isFolded() && part == level) {
                    eligible.add(p);
                }
            }

            if (!pots.isEmpty() && pots.get(pots.size() - 1).eligible().equals(eligible)) {
                Pot last = pots.remove(pots.size() - 1);
                pots.add(new Pot(last.amount() + amount, eligible));
            } else {
                pots.add(new Pot(amount, eligible));
            }
        }

        int rest = left.values().stream().mapToInt(Integer::intValue).sum();
        if (rest > 0 && !pots.isEmpty()) {
            Pot last = pots.remove(pots.size() - 1);
            pots.add(new Pot(last.amount() + rest, last.eligible()));
        }
        return pots;
    }
}
