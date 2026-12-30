package poker.bots;

import poker.engine.Action;
import poker.engine.ActionType;
import poker.engine.PlayerView;
import poker.engine.Strategy;

/** бот который только чекает или коллит */
public class PassiveBot implements Strategy {

    @Override
    public Action decide(PlayerView view) {
        if (view.can(ActionType.CHECK)) {
            return Action.check();
        }
        if (view.can(ActionType.CALL)) {
            return Action.call();
        }
        return Action.allIn();
    }

    @Override
    public String title() {
        return "passive";
    }
}
