package poker.stats;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import poker.engine.GameEvent;
import poker.engine.HandResult;
import poker.engine.PokerGame;
import poker.save.SeatConfig;
import poker.save.TableConfig;

class StatsTest {

    private static final TableConfig BASE = new TableConfig(1, 5, 10, 1000, List.of(
            new SeatConfig("P1", 1000, "passive"),
            new SeatConfig("P2", 1000, "tight"),
            new SeatConfig("P3", 1000, "loose"),
            new SeatConfig("P4", 1000, "maniac")));

    @Test
    void reportOnHandMadeData() {
        TableConfig cfg = new TableConfig(1, 5, 10, 100, List.of(
                new SeatConfig("A", 100, "tight"),
                new SeatConfig("B", 100, "loose")));
        List<HandResult> results = List.of(
                new HandResult(1, 20, true, Map.of("A", 20)),
                new HandResult(2, 40, false, Map.of("B", 40)),
                new HandResult(3, 60, true, Map.of("A", 30, "B", 30)),
                new HandResult(4, 80, true, Map.of("A", 80)));

        TableRun run = new TableRun(cfg, results, Map.of("A", 150, "B", 50), Map.of("B", 1));
        TournamentReport r = StatsCalculator.report(List.of(run));

        assertEquals(4, r.hands());
        assertEquals(50.0, r.averagePot(), 1e-9);
        assertEquals(80, r.maxPot());
        assertEquals(0.75, r.showdownRate(), 1e-9);

        StrategyStats tight = r.strategies().get(0);
        assertEquals("tight", tight.strategy());
        assertEquals(3, tight.potsWon());
        assertEquals(0.75, tight.winShare(), 1e-9);
        assertEquals(50, tight.profit());
        assertEquals(125.0, tight.bbPer100(), 1e-9);
        StrategyStats loose = r.strategies().get(1);
        assertEquals(-150, loose.profit());
    }

    @Test
    void potsWonByPlayerCountsSplitPotsForBoth() {
        Map<String, Long> won = StatsCalculator.potsWonByPlayer(List.of(
                new HandResult(1, 20, true, Map.of("A", 20)),
                new HandResult(2, 60, true, Map.of("A", 30, "B", 30))));
        assertEquals(2L, won.get("A"));
        assertEquals(1L, won.get("B"));
    }

    @Test
    void rebuyGamePlaysAllHandsAndKeepsChips() {
        PokerGame g = BASE.createGame(null);
        int[] rebuyEvents = {0};
        g.events().subscribe(e -> {
            if (e instanceof GameEvent.Rebuy) {
                rebuyEvents[0]++;
            }
        });
        g.play(1000);
        assertEquals(1000, g.getResults().size());
        int rebuys = g.getRebuys().values().stream().mapToInt(Integer::intValue).sum();
        assertEquals(rebuyEvents[0], rebuys);
        int chips = g.stacks().values().stream().mapToInt(Integer::intValue).sum();
        assertEquals(4000 + rebuys * 1000, chips);
    }

    @Test
    void parallelRunGivesSameResultAsSequential() throws InterruptedException {
        List<TableConfig> tables = Tournament.tables(BASE, 6);
        List<TableRun> seq = Tournament.runSequential(tables, 200);
        List<TableRun> par = Tournament.runParallel(tables, 200, 4);
        assertEquals(seq, par);
        assertEquals(StatsCalculator.report(seq), StatsCalculator.report(par));
    }

    @Test
    void thousandHandsTournamentReport() {
        TableRun run = Tournament.runTable(BASE, 1000);
        TournamentReport r = StatsCalculator.report(List.of(run));
        assertEquals(1000, r.hands());
        assertEquals(4, r.strategies().size());

        assertEquals(0, r.strategies().stream().mapToLong(StrategyStats::profit).sum());
        assertTrue(r.showdownRate() > 0 && r.showdownRate() < 1);
    }

    @Test
    void reportJsonRoundTrip(@TempDir Path dir) throws IOException {
        TournamentReport r = StatsCalculator.report(List.of(Tournament.runTable(BASE, 100)));
        Path file = dir.resolve("report.json");
        ReportWriter.writeJson(r, file);
        assertEquals(r, ReportWriter.readJson(file));
        assertTrue(ReportWriter.toText(r).contains("maniac"));
    }
}
