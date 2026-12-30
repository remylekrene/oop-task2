package poker.stats;

import java.util.List;
import java.util.Map;

import poker.engine.HandResult;
import poker.save.TableConfig;

/** результат одного стола в турнире */
public record TableRun(TableConfig config, List<HandResult> results,
                       Map<String, Integer> finalStacks, Map<String, Integer> rebuys) {

    public TableRun {
        results = List.copyOf(results);
        finalStacks = Map.copyOf(finalStacks);
        rebuys = Map.copyOf(rebuys);
    }
}
