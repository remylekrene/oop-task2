package poker.save;

import com.fasterxml.jackson.annotation.JsonIgnore;

public record SeatConfig(String name, int chips, String strategy) {

    public static final String HUMAN = "human";

    @JsonIgnore
    public boolean isHuman() {
        return HUMAN.equals(strategy);
    }
}
