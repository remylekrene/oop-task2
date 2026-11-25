package poker.engine;

import java.util.Objects;

public record Action(ActionType type, int amount) {

    public Action {
        Objects.requireNonNull(type);
        if (type != ActionType.RAISE) {
            amount = 0;
        } else if (amount <= 0) {
            throw new IllegalArgumentException("Повышение должно быть больше нуля");
        }
    }

    public static Action fold() {
        return new Action(ActionType.FOLD, 0);
    }

    public static Action check() {
        return new Action(ActionType.CHECK, 0);
    }

    public static Action call() {
        return new Action(ActionType.CALL, 0);
    }

    public static Action raiseTo(int total) {
        return new Action(ActionType.RAISE, total);
    }

    public static Action allIn() {
        return new Action(ActionType.ALL_IN, 0);
    }

    @Override
    public String toString() {
        return type == ActionType.RAISE ? type.getTitle() + " " + amount : type.getTitle();
    }
}
