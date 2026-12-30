package poker.eval;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import poker.cards.Card;
import poker.cards.Rank;

/** результат оценки руки комбинация ранги для кикеров и 5 карт */
public record HandValue(HandCategory category, List<Rank> ranks, List<Card> cards) implements Comparable<HandValue> {

    private static final Comparator<List<Rank>> RANKS_LEXICOGRAPHIC = (a, b) -> {
        for (int i = 0; i < Math.min(a.size(), b.size()); i++) {
            int c = a.get(i).compareTo(b.get(i));
            if (c != 0) {
                return c;
            }
        }
        return Integer.compare(a.size(), b.size());
    };

    public static final Comparator<HandValue> COMPARATOR =
            Comparator.comparing(HandValue::category).thenComparing(HandValue::ranks, RANKS_LEXICOGRAPHIC);

    public HandValue {
        ranks = List.copyOf(ranks);
        cards = List.copyOf(cards);
    }

    @Override
    public int compareTo(HandValue other) {
        return COMPARATOR.compare(this, other);
    }

    /** текст для вывода */
    public String describe() {
        String r = ranks.stream().map(x -> String.valueOf(x.getSymbol())).collect(Collectors.joining(", "));
        return category.getTitle() + " (" + r + ")";
    }
}
