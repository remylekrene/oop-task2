package poker.save;

import poker.engine.Action;
import poker.engine.ActionType;

/** один ход для записи в json */
public record ActionRecord(int hand, String player, ActionType type, int amount) {

    /** перевести обратно в Action */
    public Action toAction() {
        return type == ActionType.RAISE ? Action.raiseTo(amount) : new Action(type, 0);
    }
}
