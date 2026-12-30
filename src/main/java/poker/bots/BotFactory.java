package poker.bots;

import java.util.List;
import java.util.Random;

import poker.engine.Strategy;

/** делает ботов по названию */
public final class BotFactory {

    public static final List<String> TYPES = List.of("passive", "random", "tight", "normal", "loose", "maniac");

    private BotFactory() {
    }

    /** создать бота */
    public static Strategy create(String type, long gameSeed, int seat) {
        Random r = new Random(gameSeed * 1_000_003L + seat * 7919L + 1);
        return switch (type) {
            case "passive" -> new PassiveBot();
            case "random" -> new RandomBot(r);
            case "tight" -> new ThresholdBot("tight", 0.55, 0.75, 0.02, r);
            case "normal" -> new ThresholdBot("normal", 0.40, 0.65, 0.05, r);
            case "loose" -> new ThresholdBot("loose", 0.25, 0.55, 0.08, r);
            case "maniac" -> new ThresholdBot("maniac", 0.15, 0.35, 0.20, r);
            default -> throw new IllegalArgumentException("Неизвестный тип бота: " + type + ", есть: " + TYPES);
        };
    }
}
