package poker.cards;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** одна карта */
public record Card(Rank rank, Suit suit) {

    public static final Comparator<Card> BY_RANK = Comparator.comparing(Card::rank).thenComparing(Card::suit);

    public Card {
        Objects.requireNonNull(rank);
        Objects.requireNonNull(suit);
    }

    /** разобрать строку типа As или Td */
    public static Card parse(String text) {
        if (text == null || text.length() != 2) {
            throw new IllegalArgumentException("Карта записывается двумя символами, например As: " + text);
        }
        return new Card(Rank.fromSymbol(text.charAt(0)), Suit.fromLetter(text.charAt(1)));
    }

    /** разобрать карты через пробел */
    public static List<Card> parseList(String text) {
        List<Card> result = new ArrayList<>();
        for (String part : text.trim().split("\\s+")) {
            if (!part.isEmpty()) {
                result.add(parse(part));
            }
        }
        return result;
    }

    @Override
    public String toString() {
        return "" + rank.getSymbol() + suit.getLetter();
    }

    /** вывод с значком масти */
    public String pretty() {
        return rank.getSymbol() + suit.getSymbol();
    }
}
