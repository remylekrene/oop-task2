package poker.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import poker.bots.PassiveBot;
import poker.bots.RandomBot;

class PokerGameTest {

    private static PokerGame newGame(long seed) {
        PokerGame g = new PokerGame(seed, 5, 10);
        Random botRandom = new Random(seed + 1);
        g.addPlayer("Боб", 500, new RandomBot(botRandom));
        g.addPlayer("Алиса", 500, new PassiveBot());
        g.addPlayer("Ева", 500, new RandomBot(botRandom));
        g.addPlayer("Дэн", 500, new RandomBot(botRandom));
        return g;
    }

    @Test
    void fullGameFromFixedSeedEndsAndKeepsChips() {
        PokerGame g = newGame(2024);
        List<HandResult> results = g.play(5000);
        assertTrue(g.isOver(), "за 5000 раздач кто-то должен выиграть всё");
        int total = g.getPlayers().stream().mapToInt(Player::getChips).sum();
        assertEquals(2000, total);
        assertEquals(results.size(), g.getResults().size());
        assertEquals(1, g.getPlayers().stream().filter(p -> p.getChips() > 0).count());
    }

    @Test
    void sameSeedGivesSameGame() {
        PokerGame g1 = newGame(77);
        PokerGame g2 = newGame(77);
        List<GameEvent> log1 = new ArrayList<>();
        List<GameEvent> log2 = new ArrayList<>();
        g1.events().subscribe(log1::add);
        g2.events().subscribe(log2::add);
        g1.play(100);
        g2.play(100);
        assertEquals(log1, log2);
        assertEquals(g1.stacks(), g2.stacks());
    }

    @Test
    void differentSeedsGiveDifferentGames() {
        PokerGame g1 = newGame(1);
        PokerGame g2 = newGame(2);
        g1.play(30);
        g2.play(30);
        assertNotEquals(g1.getResults(), g2.getResults());
    }

    @Test
    void buttonMovesEveryHand() {
        PokerGame g = newGame(5);
        List<String> buttons = new ArrayList<>();
        g.events().subscribe(e -> {
            if (e instanceof GameEvent.HandStarted hs) {
                buttons.add(hs.button());
            }
        });
        g.play(4);
        assertEquals(List.of("Боб", "Алиса", "Ева", "Дэн"), buttons);
    }

    @Test
    void cannotStartNewHandBeforeFinishingCurrent() {
        PokerGame g = newGame(3);
        g.startHand();
        assertThrows(IllegalStateException.class, g::startHand);
    }

    @Test
    void cannotAddPlayersAfterStartOrWithSameName() {
        PokerGame g = newGame(3);
        assertThrows(IllegalArgumentException.class, () -> g.addPlayer("Боб", 100, new PassiveBot()));
        g.playHand();
        assertThrows(IllegalStateException.class, () -> g.addPlayer("Новый", 100, new PassiveBot()));
    }

    @Test
    void lambdaStrategyAndEliminationEvent() {
        PokerGame g = new PokerGame(10, 5, 10);

        g.addPlayer("Маньяк", 100, v -> Action.allIn());
        g.addPlayer("Тихоня", 100, new PassiveBot());
        List<String> out = new ArrayList<>();
        g.events().subscribe(e -> {
            if (e instanceof GameEvent.PlayerEliminated pe) {
                out.add(pe.player());
            }
        });
        g.play(1000);
        assertTrue(g.isOver());
        assertEquals(1, out.size());
        assertEquals(200, g.getPlayers().stream().mapToInt(Player::getChips).sum());
    }

    @Test
    void botMakingIllegalMoveCausesException() {
        PokerGame g = new PokerGame(10, 5, 10);
        g.addPlayer("Чекер", 100, v -> Action.check());
        g.addPlayer("Тихоня", 100, new PassiveBot());
        assertThrows(IllegalActionException.class, g::playHand);
    }
}
