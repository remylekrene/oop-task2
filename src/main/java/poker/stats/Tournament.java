package poker.stats;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import poker.engine.PokerGame;
import poker.save.TableConfig;

/** запуск нескольких столов подряд или в потоках */
public final class Tournament {

    private Tournament() {
    }

    /** прогнать один стол */
    public static TableRun runTable(TableConfig config, int hands) {
        PokerGame game = config.createGame(null);
        game.play(hands);
        return new TableRun(config, game.getResults(), game.stacks(), game.getRebuys());
    }

    /** прогон в один поток */
    public static List<TableRun> runSequential(List<TableConfig> configs, int hands) {
        return configs.stream().map(c -> runTable(c, hands)).toList();
    }

    /** прогон в пуле потоков */
    public static List<TableRun> runParallel(List<TableConfig> configs, int hands, int threads)
            throws InterruptedException {
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Callable<TableRun>> tasks = new ArrayList<>();
            for (TableConfig c : configs) {
                tasks.add(() -> runTable(c, hands));
            }
            List<TableRun> result = new ArrayList<>();
            for (Future<TableRun> f : pool.invokeAll(tasks)) {
                try {
                    result.add(f.get());
                } catch (ExecutionException e) {

                    if (e.getCause() instanceof RuntimeException re) {
                        throw re;
                    }
                    throw new IllegalStateException(e.getCause());
                }
            }
            return result;
        } finally {
            pool.shutdown();
        }
    }

    /** список столов с разными seed */
    public static List<TableConfig> tables(TableConfig base, int count) {
        List<TableConfig> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            list.add(base.withSeed(base.seed() + i));
        }
        return list;
    }
}
