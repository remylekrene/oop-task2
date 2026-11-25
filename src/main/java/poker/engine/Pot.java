package poker.engine;

import java.util.List;

public record Pot(int amount, List<Player> eligible) {

    public Pot {
        eligible = List.copyOf(eligible);
    }
}
