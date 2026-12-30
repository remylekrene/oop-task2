package poker.engine;

import java.util.Objects;

/** ход игрока */
public record Action(ActionType type, int amount) {

    public Action {
        Objects.requireNonNull(type);
        if (type != ActionType.RAISE) {
            amount = 0;
        } else if (amount <= 0) {
            throw new IllegalArgumentException("Повышение должно быть больше нуля");
        }
    }

    /** сбросить */
    public static Action fold() {
        return new Action(ActionType.FOLD, 0);
    }

    /** чек */
    public static Action check() {
        return new Action(ActionType.CHECK, 0);
    }

    /** уравнять */
    public static Action call() {
        return new Action(ActionType.CALL, 0);
    }

    /** повысить до суммы */
    public static Action raiseTo(int total) {
        return new Action(ActionType.RAISE, total);
    }

    /** ва банк */
    public static Action allIn() {
        return new Action(ActionType.ALL_IN, 0);
    }

    @Override
    public String toString() {
        return type == ActionType.RAISE ? type.getTitle() + " " + amount : type.getTitle();
    }
}
