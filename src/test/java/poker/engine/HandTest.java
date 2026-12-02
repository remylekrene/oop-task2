package poker.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import poker.cards.Card;
import poker.cards.Deck;

class HandTest {

    static Deck deck3(String a, String b, String c, String board) {
        List<Card> ca = Card.parseList(a);
        List<Card> cb = Card.parseList(b);
        List<Card> cc = Card.parseList(c);
        List<Card> bd = Card.parseList(board);
        List<Card> burn = burnCards(ca, cb, cc, bd);
        List<Card> order = new ArrayList<>(List.of(cb.get(0), cc.get(0), ca.get(0), cb.get(1), cc.get(1), ca.get(1)));
        order.add(burn.get(0));
        order.addAll(bd.subList(0, 3));
        order.add(burn.get(1));
        order.add(bd.get(3));
        order.add(burn.get(2));
        order.add(bd.get(4));
        return Deck.stacked(order);
    }

    @SafeVarargs
    private static List<Card> burnCards(List<Card>... used) {
        Set<Card> all = new HashSet<>();
        for (List<Card> l : used) {
            all.addAll(l);
        }
        return new Deck().remaining().stream().filter(c -> !all.contains(c)).limit(3).toList();
    }

    private Player a;
    private Player b;
    private Player c;

    private Hand hand3(int stackA, int stackB, int stackC, Deck deck) {
        a = new Player("A", stackA);
        b = new Player("B", stackB);
        c = new Player("C", stackC);
        Hand h = new Hand(1, List.of(a, b, c), 0, 5, 10, deck, null);
        h.start();
        return h;
    }

    private Hand hand3(Deck deck) {
        return hand3(1000, 1000, 1000, deck);
    }

    private static Deck anyDeck() {
        return new Deck();
    }

    private static int totalChips(Hand h) {
        return h.getPlayers().stream().mapToInt(Player::getChips).sum();
    }

    @Test
    void blindsAndFirstToActWithThreePlayers() {
        Hand h = hand3(anyDeck());
        assertEquals(5, b.getBet());
        assertEquals(10, c.getBet());
        assertSame(a, h.currentPlayer());
        assertEquals(15, h.pot());
        assertEquals(20, h.minRaiseTo());
        Set<ActionType> legal = h.legalActions();
        assertTrue(legal.contains(ActionType.CALL));
        assertTrue(legal.contains(ActionType.RAISE));
        assertFalse(legal.contains(ActionType.CHECK));
    }

    @Test
    void headsUpButtonIsSmallBlindAndActsFirstPreflopOnly() {
        Player x = new Player("X", 500);
        Player y = new Player("Y", 500);
        Hand h = new Hand(1, List.of(x, y), 0, 5, 10, anyDeck(), null);
        h.start();
        assertEquals(5, x.getBet());
        assertEquals(10, y.getBet());
        assertSame(x, h.currentPlayer());
        h.act(x, Action.call());
        assertSame(y, h.currentPlayer());
        h.act(y, Action.check());
        assertEquals("Флоп", h.getStreetName());
        assertSame(y, h.currentPlayer());
    }

    @Test
    void checkWhenFacingBetThrows() {
        Hand h = hand3(anyDeck());
        IllegalActionException ex = assertThrows(IllegalActionException.class, () -> h.act(a, Action.check()));
        assertTrue(ex.getMessage().contains("10"));
    }

    @Test
    void actingOutOfTurnThrows() {
        Hand h = hand3(anyDeck());
        assertThrows(IllegalActionException.class, () -> h.act(b, Action.call()));
    }

    @Test
    void minimumRaiseIsEnforced() {
        Hand h = hand3(anyDeck());
        assertThrows(IllegalActionException.class, () -> h.act(a, Action.raiseTo(15)));
        h.act(a, Action.raiseTo(30));
        assertEquals(50, h.minRaiseTo());
        assertThrows(IllegalActionException.class, () -> h.act(b, Action.raiseTo(45)));
        assertThrows(IllegalActionException.class, () -> h.act(b, Action.raiseTo(5000)));
        h.act(b, Action.raiseTo(50));
        assertEquals(50, h.getCurrentBet());
    }

    @Test
    void everybodyFoldsToBigBlind() {
        Hand h = hand3(anyDeck());
        h.act(a, Action.fold());
        h.act(b, Action.fold());
        assertTrue(h.isFinished());
        assertEquals(1005, c.getChips());
        assertEquals(995, b.getChips());
        HandResult r = h.getResult();
        assertFalse(r.showdown());
        assertEquals(10, r.pot());
        assertTrue(h.getEvents().contains(new GameEvent.UncalledBetReturned("C", 5)));
    }

    @Test
    void bigBlindHasOptionThenFlopIsDealt() {
        Hand h = hand3(anyDeck());
        h.act(a, Action.call());
        h.act(b, Action.call());
        assertSame(c, h.currentPlayer());
        assertTrue(h.legalActions().contains(ActionType.CHECK));
        h.act(c, Action.check());
        assertEquals("Флоп", h.getStreetName());
        assertEquals(3, h.getBoard().size());
        assertSame(b, h.currentPlayer());
        assertEquals(0, h.getCurrentBet());
    }

    @Test
    void checkDownToShowdownBestHandWins() {

        Hand h = hand3(deck3("As Ad", "Ks Kd", "7c 2d", "3h 8s 9c Jd 4h"));
        h.act(a, Action.call());
        h.act(b, Action.call());
        h.act(c, Action.check());
        for (int street = 0; street < 3; street++) {
            h.act(b, Action.check());
            h.act(c, Action.check());
            h.act(a, Action.check());
        }
        assertTrue(h.isFinished());
        assertTrue(h.getResult().showdown());
        assertEquals(1020, a.getChips());
        assertEquals(990, b.getChips());
        assertEquals(3000, totalChips(h));
        assertEquals(5, h.getBoard().size());
    }

    @Test
    void splitPotOddChipGoesLeftOfButton() {

        Hand h = hand3(deck3("2c 2d", "Ks Kd", "3c 3d", "5h 6s 7c 8d 9h"));
        h.act(a, Action.call());
        h.act(b, Action.fold());
        h.act(c, Action.check());
        for (int street = 0; street < 3; street++) {
            h.act(c, Action.check());
            h.act(a, Action.check());
        }

        assertEquals(1003, c.getChips());
        assertEquals(1002, a.getChips());
        assertEquals(3000, totalChips(h));
    }

    @Test
    void sidePotsWithDifferentStacks() {

        Hand h = hand3(50, 100, 200, deck3("As Ad", "Ks Kd", "Qs Qd", "2h 7s 9c 3d 4c"));
        h.act(a, Action.allIn());
        h.act(b, Action.allIn());
        h.act(c, Action.call());

        assertTrue(h.isFinished());
        List<GameEvent.PotAwarded> pots = h.getEvents().stream()
                .filter(e -> e instanceof GameEvent.PotAwarded).map(e -> (GameEvent.PotAwarded) e).toList();
        assertEquals(2, pots.size());
        assertEquals(150, pots.get(0).amount());
        assertEquals(List.of("A"), pots.get(0).winners());
        assertEquals(100, pots.get(1).amount());
        assertEquals(List.of("B"), pots.get(1).winners());
        assertEquals(150, a.getChips());
        assertEquals(100, b.getChips());
        assertEquals(100, c.getChips());
        long streets = h.getEvents().stream().filter(e -> e instanceof GameEvent.StreetStarted).count();
        assertEquals(3, streets);
    }

    @Test
    void uncalledPartOfAllInIsReturned() {
        Hand h = hand3(1000, 1000, 200, deck3("As Ad", "Ks Kd", "Qs Qd", "2h 7s 9c 3d 4c"));
        h.act(a, Action.allIn());
        h.act(b, Action.fold());
        h.act(c, Action.call());
        assertTrue(h.getEvents().contains(new GameEvent.UncalledBetReturned("A", 800)));
        assertEquals(405, h.getResult().pot());
        assertEquals(1205, a.getChips());
        assertEquals(0, c.getChips());
    }

    @Test
    void incompleteAllInRaiseDoesNotReopenBetting() {
        Hand h = hand3(1000, 130, 1000, deck3("As Ad", "Ks Kd", "Qs Qd", "2h 7s 9c 3d 4c"));
        h.act(a, Action.raiseTo(100));
        h.act(b, Action.allIn());
        h.act(c, Action.fold());
        assertSame(a, h.currentPlayer());
        Set<ActionType> legal = h.legalActions();
        assertTrue(legal.contains(ActionType.CALL));
        assertFalse(legal.contains(ActionType.RAISE));
        assertFalse(legal.contains(ActionType.ALL_IN));
        assertThrows(IllegalActionException.class, () -> h.act(a, Action.raiseTo(500)));
        h.act(a, Action.call());
        assertTrue(h.isFinished());
        assertEquals(1000 - 130 + 130 + 130 + 10, a.getChips());
    }

    @Test
    void cannotActAfterHandIsFinished() {
        Hand h = hand3(anyDeck());
        h.act(a, Action.fold());
        h.act(b, Action.fold());
        assertNull(h.currentPlayer());
        assertThrows(IllegalActionException.class, () -> h.act(c, Action.check()));
        assertThrows(IllegalStateException.class, h::viewForCurrent);
    }

    @Test
    void playerViewShowsOnlyOwnCards() {
        Hand h = hand3(deck3("As Ad", "Ks Kd", "Qs Qd", "2h 7s 9c 3d 4c"));
        PlayerView v = h.viewForCurrent();
        assertEquals("A", v.name());
        assertEquals(Card.parseList("As Ad"), v.holeCards());
        assertEquals(10, v.toCall());
        assertEquals(15, v.pot());
        assertEquals(1000, v.maxRaiseTo());
        assertThrows(UnsupportedOperationException.class, () -> v.holeCards().clear());
    }

    @Test
    void foldedPlayerChipsStayInPot() {
        Hand h = hand3(1000, 1000, 300, anyDeck());
        h.act(a, Action.raiseTo(300));
        h.act(b, Action.call());
        h.act(c, Action.allIn());

        h.act(b, Action.raiseTo(100));
        h.act(a, Action.raiseTo(300));
        h.act(b, Action.fold());
        assertTrue(h.isFinished());

        List<Pot> pots = h.pots();
        assertEquals(900, pots.get(0).amount());
        assertEquals(List.of(a, c), pots.get(0).eligible());
        assertEquals(200, pots.get(1).amount());
        assertEquals(List.of(a), pots.get(1).eligible());
        assertEquals(2300, totalChips(h));
    }

    @Test
    void wrongHandSetupThrows() {
        Player x = new Player("X", 100);
        Player broke = new Player("Y", 0);
        assertThrows(IllegalArgumentException.class,
                () -> new Hand(1, List.of(x), 0, 5, 10, anyDeck(), null));
        assertThrows(IllegalArgumentException.class,
                () -> new Hand(1, List.of(x, broke), 0, 5, 10, anyDeck(), null));
        assertThrows(IllegalArgumentException.class,
                () -> new Hand(1, List.of(x, new Player("X", 100)), 0, 5, 10, anyDeck(), null));
    }
}
