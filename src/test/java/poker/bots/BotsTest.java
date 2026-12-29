package poker.bots;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

import poker.cards.Card;
import poker.engine.Action;
import poker.engine.ActionType;
import poker.engine.PlayerView;
import poker.engine.PokerGame;
import poker.engine.Strategy;

class BotsTest {

    private static PlayerView facingRaise(String hole) {

        return new PlayerView("bot", Card.parseList(hole), List.of(), "Префлоп", 990, 10, 30, 55, 70, 1000,
                10, 3, Set.of(ActionType.FOLD, ActionType.CALL, ActionType.RAISE, ActionType.ALL_IN));
    }

    @Test
    void preflopStrengthOrder() {
        double aces = HandStrength.estimate(Card.parseList("As Ah"), List.of());
        double aceKingSuited = HandStrength.estimate(Card.parseList("As Ks"), List.of());
        double sevenTwo = HandStrength.estimate(Card.parseList("7c 2d"), List.of());
        assertEquals(1.0, aces, 1e-9);
        assertTrue(aces > aceKingSuited);
        assertTrue(aceKingSuited > sevenTwo);
        assertTrue(sevenTwo < 0.1);
    }

    @Test
    void postflopStrengthFollowsCombination() {
        List<Card> board = Card.parseList("2h 7h 9h Kc 3d");
        double flush = HandStrength.estimate(Card.parseList("Ah 4h"), board);
        double pair = HandStrength.estimate(Card.parseList("Kd 5s"), board);
        double nothing = HandStrength.estimate(Card.parseList("Jc 4s"), board);
        assertTrue(flush > pair);
        assertTrue(pair > nothing);
    }

    @Test
    void boardPlaysIsWeak() {

        double s = HandStrength.estimate(Card.parseList("2c 2d"), Card.parseList("5h 6s 7c 8d 9h"));
        assertEquals(0.1, s, 1e-9);
    }

    @Test
    void tightBotFoldsJunkAndRaisesAces() {
        Strategy tight = BotFactory.create("tight", 1, 0);

        int folds = 0;
        for (int i = 0; i < 50; i++) {
            if (tight.decide(facingRaise("7c 2d")).type() == ActionType.FOLD) {
                folds++;
            }
        }
        assertTrue(folds >= 45, "тайтовый бот должен сбрасывать 72: " + folds);
        Action withAces = tight.decide(facingRaise("As Ah"));
        assertEquals(ActionType.RAISE, withAces.type());
        assertTrue(withAces.amount() >= 70);
    }

    @Test
    void wrongThresholdsAndUnknownTypeThrow() {
        assertThrows(IllegalArgumentException.class, () -> new ThresholdBot("x", 1.5, 0.5, 0, new Random()));
        assertThrows(IllegalArgumentException.class, () -> BotFactory.create("superbot", 1, 0));
    }

    @Test
    void allBotTypesPlayOnlyLegalMoves() {

        PokerGame g = new PokerGame(99, 5, 10);
        g.setRebuyStack(500);
        for (int i = 0; i < BotFactory.TYPES.size(); i++) {
            String type = BotFactory.TYPES.get(i);
            g.addPlayer(type, 500, BotFactory.create(type, 99, i));
        }
        g.play(500);
        assertEquals(500, g.getResults().size());
    }

    @Test
    void sameSeedAndSeatGiveSameBotBehaviour() {
        Strategy a = BotFactory.create("maniac", 5, 2);
        Strategy b = BotFactory.create("maniac", 5, 2);
        for (int i = 0; i < 20; i++) {
            assertEquals(a.decide(facingRaise("9c 8c")), b.decide(facingRaise("9c 8c")));
        }
    }
}
