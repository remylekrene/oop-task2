package poker.bots;

import java.util.Random;

import poker.engine.Action;
import poker.engine.ActionType;
import poker.engine.PlayerView;
import poker.engine.Strategy;

/** бот со случайными ходами */
public class RandomBot implements Strategy {

    private final Random random;

    /** бот со своим random */
    public RandomBot(Random random) {
        this.random = random;
    }

    @Override
    public Action decide(PlayerView view) {
        int roll = random.nextInt(100);
        if (view.can(ActionType.CHECK)) {
            if (roll < 75 || !view.can(ActionType.RAISE)) {
                return Action.check();
            }
            return randomRaise(view);
        }

        if (roll < 20) {
            return Action.fold();
        }
        if (roll < 88 || !view.can(ActionType.RAISE)) {
            return view.can(ActionType.CALL) ? Action.call() : Action.allIn();
        }
        return randomRaise(view);
    }

    private Action randomRaise(PlayerView view) {
        int min = view.minRaiseTo();
        int max = view.maxRaiseTo();

        int top = Math.min(max, min + view.pot() / 2);
        int to = top > min ? min + random.nextInt(top - min + 1) : min;
        if (to >= max) {
            return Action.allIn();
        }
        return Action.raiseTo(to);
    }

    @Override
    public String title() {
        return "random";
    }
}
