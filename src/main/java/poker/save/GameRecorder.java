package poker.save;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import poker.engine.ActionType;
import poker.engine.GameEvent;

/** слушает события игры и пишет ходы в список */
public class GameRecorder implements Consumer<GameEvent> {

    private final List<ActionRecord> actions = new ArrayList<>();
    private int hand;

    @Override
    public void accept(GameEvent event) {
        switch (event) {
            case GameEvent.HandStarted e -> hand = e.handNumber();
            case GameEvent.PlayerActed e -> actions.add(new ActionRecord(hand, e.player(), e.type(),
                    e.type() == ActionType.RAISE ? e.betAfter() : 0));
            default -> {

            }
        }
    }

    /** все записанные ходы */
    public List<ActionRecord> getActions() {
        return List.copyOf(actions);
    }
}
