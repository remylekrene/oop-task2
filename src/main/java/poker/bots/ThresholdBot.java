package poker.bots;

import java.util.Random;

import poker.engine.Action;
import poker.engine.ActionType;
import poker.engine.PlayerView;
import poker.engine.Strategy;

/** бот с порогами на вход рейз и блеф */
public class ThresholdBot implements Strategy {

    private final String title;
    private final double enterThreshold;
    private final double raiseThreshold;
    private final double bluffChance;
    private final Random random;

    /** создать бота с порогами от 0 до 1 */
    public ThresholdBot(String title, double enterThreshold, double raiseThreshold, double bluffChance, Random random) {
        if (enterThreshold < 0 || enterThreshold > 1 || raiseThreshold < 0 || raiseThreshold > 1
                || bluffChance < 0 || bluffChance > 1) {
            throw new IllegalArgumentException("Пороги и вероятность должны быть от 0 до 1");
        }
        this.title = title;
        this.enterThreshold = enterThreshold;
        this.raiseThreshold = raiseThreshold;
        this.bluffChance = bluffChance;
        this.random = random;
    }

    @Override
    public Action decide(PlayerView v) {
        double s = HandStrength.estimate(v.holeCards(), v.board());
        boolean bluff = random.nextDouble() < bluffChance;

        if (v.can(ActionType.CHECK)) {
            if ((s >= raiseThreshold || bluff) && v.can(ActionType.RAISE)) {
                return bet(v);
            }
            return Action.check();
        }

        if ((s >= raiseThreshold || bluff) && v.can(ActionType.RAISE)) {
            return bet(v);
        }

        double price = (double) v.toCall() / (v.pot() + v.toCall());
        double need = enterThreshold + price * 0.3;
        if (s >= need || (v.toCall() <= v.bigBlind() && s >= enterThreshold * 0.8)) {
            return v.can(ActionType.CALL) ? Action.call() : Action.allIn();
        }
        return Action.fold();
    }

    private Action bet(PlayerView v) {
        int to = Math.max(v.minRaiseTo(), v.bet() + v.toCall() + v.pot() * 2 / 3);
        if (to >= v.maxRaiseTo()) {
            return Action.allIn();
        }
        return Action.raiseTo(to);
    }

    @Override
    public String title() {
        return title;
    }

    /** порог входа */
    public double getEnterThreshold() {
        return enterThreshold;
    }

    /** порог рейза */
    public double getRaiseThreshold() {
        return raiseThreshold;
    }
}
