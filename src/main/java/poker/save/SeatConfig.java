package poker.save;

import com.fasterxml.jackson.annotation.JsonIgnore;

/** настройки одного игрока */
public record SeatConfig(String name, int chips, String strategy) {

    public static final String HUMAN = "human";

    /** человек или бот */
    @JsonIgnore
    public boolean isHuman() {
        return HUMAN.equals(strategy);
    }
}
