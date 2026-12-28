package poker.save;

import poker.engine.Action;
import poker.engine.ActionType;

public record ActionRecord(int hand, String player, ActionType type, int amount) {

    public Action toAction() {
        return type == ActionType.RAISE ? Action.raiseTo(amount) : new Action(type, 0);
    }
}
