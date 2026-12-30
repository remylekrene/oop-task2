package poker.cards;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** колода 52 карты */
public class Deck {

    private final List<Card> cards;

    /** новая колода */
    public Deck() {
        cards = new ArrayList<>(52);
        for (Suit s : Suit.values()) {
            for (Rank r : Rank.values()) {
                cards.add(new Card(r, s));
            }
        }
    }

    private Deck(List<Card> order) {
        this.cards = new ArrayList<>(order);
    }

    /** перемешанная колода */
    public static Deck shuffled(Random random) {
        Deck deck = new Deck();
        Collections.shuffle(deck.cards, random);
        return deck;
    }

    /** колода с заданными картами сверху для тестов */
    public static Deck stacked(List<Card> top) {
        Set<Card> unique = new LinkedHashSet<>(top);
        if (unique.size() != top.size()) {
            throw new IllegalArgumentException("Повторяющиеся карты в колоде");
        }
        List<Card> order = new ArrayList<>(top);
        for (Card c : new Deck().cards) {
            if (!unique.contains(c)) {
                order.add(c);
            }
        }
        return new Deck(order);
    }

    /** берет верхнюю карту */
    public Card deal() {
        if (cards.isEmpty()) {
            throw new IllegalStateException("Колода закончилась");
        }
        return cards.remove(0);
    }

    /** сколько карт осталось */
    public int size() {
        return cards.size();
    }

    /** оставшиеся карты */
    public List<Card> remaining() {
        return List.copyOf(cards);
    }
}
