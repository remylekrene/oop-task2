package poker.cards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import poker.util.Combinations;

class CardsTest {

    @Test
    void parseAndPrintCard() {
        Card c = Card.parse("As");
        assertEquals(Rank.ACE, c.rank());
        assertEquals(Suit.SPADES, c.suit());
        assertEquals("As", c.toString());
        assertEquals(new Card(Rank.TEN, Suit.HEARTS), Card.parse("th"));
        assertEquals(3, Card.parseList(" 2c  Kd 9h ").size());
    }

    @Test
    void wrongCardTextThrows() {
        assertThrows(IllegalArgumentException.class, () -> Card.parse("1s"));
        assertThrows(IllegalArgumentException.class, () -> Card.parse("Ax"));
        assertThrows(IllegalArgumentException.class, () -> Card.parse("A"));
    }

    @Test
    void deckHas52DifferentCards() {
        Deck deck = new Deck();
        assertEquals(52, deck.size());
        assertEquals(52, new HashSet<>(deck.remaining()).size());
        for (int i = 0; i < 52; i++) {
            deck.deal();
        }
        assertThrows(IllegalStateException.class, deck::deal);
    }

    @Test
    void sameSeedGivesSameShuffle() {
        List<Card> a = Deck.shuffled(new Random(123)).remaining();
        List<Card> b = Deck.shuffled(new Random(123)).remaining();
        List<Card> c = Deck.shuffled(new Random(124)).remaining();
        assertEquals(a, b);
        assertNotEquals(a, c);
    }

    @Test
    void stackedDeckDealsGivenCardsFirst() {
        Deck deck = Deck.stacked(Card.parseList("As Kd"));
        assertEquals(Card.parse("As"), deck.deal());
        assertEquals(Card.parse("Kd"), deck.deal());
        assertEquals(50, deck.size());
        assertThrows(IllegalArgumentException.class, () -> Deck.stacked(Card.parseList("As As")));
    }

    @Test
    void combinationsCount() {
        List<Integer> seven = new ArrayList<>(List.of(1, 2, 3, 4, 5, 6, 7));
        assertEquals(21, Combinations.choose(seven, 5).size());
        assertEquals(1, Combinations.choose(seven, 0).size());
        assertThrows(IllegalArgumentException.class, () -> Combinations.choose(seven, 8));
    }
}
