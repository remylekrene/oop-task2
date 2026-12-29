package poker.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import poker.engine.Action;
import poker.engine.ActionType;
import poker.engine.GameEvent;
import poker.engine.Hand;
import poker.engine.Player;
import poker.engine.PlayerView;
import poker.engine.PokerGame;
import poker.engine.Strategy;

class SaveLoadTest {

    private final GameStorage storage = new GameStorage();

    private static final TableConfig BOTS = new TableConfig(2025, 5, 10, 0, List.of(
            new SeatConfig("Боб", 1000, "tight"),
            new SeatConfig("Алиса", 1000, "normal"),
            new SeatConfig("Ева", 1000, "loose"),
            new SeatConfig("Дэн", 1000, "random")));

    private static Strategy scriptedHuman() {
        return new Strategy() {
            @Override
            public Action decide(PlayerView v) {
                return v.can(ActionType.CHECK) ? Action.check() : Action.call();
            }

            @Override
            public boolean isBot() {
                return false;
            }
        };
    }

    private static void steps(PokerGame g, int n) {
        for (int i = 0; i < n; i++) {
            Hand h = g.getCurrentHand();
            if (h == null || h.isFinished()) {
                h = g.startHand();
            }
            Player p = h.currentPlayer();
            h.act(p, g.strategyOf(p).decide(h.viewForCurrent()));
        }
    }

    private static PokerGame recordedGame(TableConfig cfg, Strategy human, GameRecorder rec) {
        PokerGame g = cfg.createGame(human);
        g.events().subscribe(rec);
        return g;
    }

    @Test
    void jsonRoundTrip() throws SaveFormatException {
        GameRecorder rec = new GameRecorder();
        PokerGame g = recordedGame(BOTS, null, rec);
        steps(g, 57);
        SavedGame saved = storage.snapshot(BOTS, g, rec);
        String json = storage.toJson(saved);
        assertTrue(json.contains("\"tight\""));
        assertEquals(saved, storage.fromJson(json));
    }

    @Test
    void restoreInTheMiddleOfHandGivesSamePosition() throws SaveFormatException {
        GameRecorder rec = new GameRecorder();
        PokerGame original = recordedGame(BOTS, null, rec);
        original.play(20);
        steps(original, 3);
        SavedGame saved = storage.snapshot(BOTS, original, rec);

        PokerGame restored = storage.restore(storage.fromJson(storage.toJson(saved)), null).game();
        Hand h1 = original.getCurrentHand();
        Hand h2 = restored.getCurrentHand();
        assertEquals(original.stacks(), restored.stacks());
        assertEquals(h1.getNumber(), h2.getNumber());
        assertEquals(h1.getBoard(), h2.getBoard());
        assertEquals(h1.pot(), h2.pot());
        assertEquals(h1.currentPlayer().getName(), h2.currentPlayer().getName());
        assertEquals(h1.currentPlayer().getHoleCards(), h2.currentPlayer().getHoleCards());
        assertEquals(original.getResults(), restored.getResults());
    }

    @Test
    void restoredGameContinuesExactlyTheSame() throws SaveFormatException {
        GameRecorder rec = new GameRecorder();
        PokerGame original = recordedGame(BOTS, null, rec);
        steps(original, 150);
        SavedGame saved = storage.snapshot(BOTS, original, rec);
        PokerGame restored = storage.restore(saved, null).game();

        List<GameEvent> log1 = new ArrayList<>();
        List<GameEvent> log2 = new ArrayList<>();
        original.events().subscribe(log1::add);
        restored.events().subscribe(log2::add);
        steps(original, 300);
        steps(restored, 300);
        assertEquals(log1, log2);
        assertEquals(original.stacks(), restored.stacks());
    }

    @Test
    void humanMovesAreTakenFromJournal() throws SaveFormatException {

        TableConfig cfg = new TableConfig(3, 5, 10, 1000, List.of(
                new SeatConfig("Я", 1000, SeatConfig.HUMAN),
                new SeatConfig("Бот", 1000, "maniac")));
        GameRecorder rec = new GameRecorder();
        PokerGame g = recordedGame(cfg, scriptedHuman(), rec);
        steps(g, 40);
        SavedGame saved = storage.snapshot(cfg, g, rec);

        Strategy mustNotBeAsked = new Strategy() {
            @Override
            public Action decide(PlayerView v) {
                throw new AssertionError("человека спросили во время повтора");
            }

            @Override
            public boolean isBot() {
                return false;
            }
        };
        PokerGame restored = storage.restore(saved, mustNotBeAsked).game();
        assertEquals(g.stacks(), restored.stacks());
    }

    @Test
    void recorderWritesEveryAction() {
        GameRecorder rec = new GameRecorder();
        PokerGame g = recordedGame(BOTS, null, rec);
        int[] acted = {0};
        g.events().subscribe(e -> {
            if (e instanceof GameEvent.PlayerActed) {
                acted[0]++;
            }
        });
        g.play(30);
        assertEquals(acted[0], rec.getActions().size());
        assertEquals(30, rec.getActions().get(rec.getActions().size() - 1).hand());
    }

    @Test
    void tamperedJournalIsDetected() {
        GameRecorder rec = new GameRecorder();
        PokerGame g = recordedGame(BOTS, null, rec);
        steps(g, 40);
        SavedGame saved = storage.snapshot(BOTS, g, rec);
        List<ActionRecord> actions = new ArrayList<>(saved.actions());
        ActionRecord first = actions.get(0);

        ActionType other = first.type() == ActionType.FOLD ? ActionType.CALL : ActionType.FOLD;
        actions.set(0, new ActionRecord(first.hand(), first.player(), other, 0));
        SavedGame tampered = new SavedGame(saved.version(), saved.config(), actions, saved.handNumber(),
                saved.stacks(), saved.board(), saved.pot());
        SaveFormatException ex = assertThrows(SaveFormatException.class, () -> storage.restore(tampered, null));
        assertTrue(ex.getMessage().contains("Ход 1"));
    }

    @Test
    void raiseWithoutAmountInJournalIsDetected() {
        GameRecorder rec = new GameRecorder();
        PokerGame g = recordedGame(BOTS, null, rec);
        steps(g, 10);
        SavedGame saved = storage.snapshot(BOTS, g, rec);
        List<ActionRecord> actions = new ArrayList<>(saved.actions());
        ActionRecord first = actions.get(0);
        actions.set(0, new ActionRecord(first.hand(), first.player(), ActionType.RAISE, 0));
        SavedGame tampered = new SavedGame(saved.version(), saved.config(), actions, saved.handNumber(),
                saved.stacks(), saved.board(), saved.pot());
        assertThrows(SaveFormatException.class, () -> storage.restore(tampered, null));
    }

    @Test
    void wrongSnapshotIsDetected() {
        GameRecorder rec = new GameRecorder();
        PokerGame g = recordedGame(BOTS, null, rec);
        steps(g, 40);
        SavedGame saved = storage.snapshot(BOTS, g, rec);
        SavedGame wrong = new SavedGame(saved.version(), saved.config(), saved.actions(), saved.handNumber(),
                java.util.Map.of("Боб", 1), saved.board(), saved.pot());
        assertThrows(SaveFormatException.class, () -> storage.restore(wrong, null));
    }

    @Test
    void brokenJsonThrowsSaveFormatException() {
        assertThrows(SaveFormatException.class, () -> storage.fromJson("это не json"));
        assertThrows(SaveFormatException.class, () -> storage.fromJson("{\"version\": 1}"));
        assertThrows(SaveFormatException.class, () -> storage.fromJson(
                "{\"version\": 99, \"config\": null, \"actions\": [], \"handNumber\": 0,"
                        + " \"stacks\": {}, \"board\": [], \"pot\": 0}"));
    }

    @Test
    void saveAndReadFile(@TempDir Path dir) throws IOException, SaveFormatException {
        GameRecorder rec = new GameRecorder();
        PokerGame g = recordedGame(BOTS, null, rec);
        steps(g, 25);
        SavedGame saved = storage.snapshot(BOTS, g, rec);
        Path file = dir.resolve("saves").resolve("game.json");
        storage.save(saved, file);
        assertTrue(Files.exists(file));
        assertEquals(saved, storage.read(file));
        assertThrows(IOException.class, () -> storage.read(dir.resolve("нет такого.json")));
    }

    @Test
    void restoreWithHumanSeatButNoHumanStrategyFails() {
        TableConfig cfg = new TableConfig(3, 5, 10, 0, List.of(
                new SeatConfig("Я", 1000, SeatConfig.HUMAN),
                new SeatConfig("Бот", 1000, "maniac")));
        SavedGame saved = new SavedGame(1, cfg, List.of(), 0, java.util.Map.of("Я", 1000, "Бот", 1000),
                List.of(), 0);
        SaveFormatException ex = assertThrows(SaveFormatException.class, () -> storage.restore(saved, null));
        assertFalse(ex.getMessage().isEmpty());
    }
}
