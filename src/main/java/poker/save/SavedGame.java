package poker.save;

import java.util.List;
import java.util.Map;

/** то что пишется в json файл сохранения */
public record SavedGame(int version, TableConfig config, List<ActionRecord> actions,
                        int handNumber, Map<String, Integer> stacks, List<String> board, int pot) {

    public static final int CURRENT_VERSION = 1;

    public SavedGame {
        actions = List.copyOf(actions);
        stacks = Map.copyOf(stacks);
        board = List.copyOf(board);
    }
}
