package poker.engine;

import java.util.List;

/** банк и кто за него борется */
public record Pot(int amount, List<Player> eligible) {

    public Pot {
        eligible = List.copyOf(eligible);
    }
}
