package poker.eval;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import poker.cards.Card;
import poker.cards.Rank;
import poker.util.Combinations;

/** ищет лучшую комбинацию */
public final class HandEvaluator {

    private HandEvaluator() {
    }

    /** лучшая пятерка из 5-7 карт */
    public static HandValue best(List<Card> cards) {
        if (cards.size() < 5 || cards.size() > 7) {
            throw new IllegalArgumentException("Нужно от 5 до 7 карт, а дано " + cards.size());
        }
        return Combinations.<Card>choose(cards, 5).stream()
                .map(HandEvaluator::evaluate5)
                .max(HandValue.COMPARATOR)
                .orElseThrow();
    }

    /** оценить 5 карт */
    public static HandValue evaluate5(List<Card> five) {
        if (five.size() != 5) {
            throw new IllegalArgumentException("Нужно ровно 5 карт");
        }
        List<Card> sorted = new ArrayList<>(five);
        sorted.sort(Card.BY_RANK.reversed());

        Map<Rank, Integer> counts = new EnumMap<>(Rank.class);
        for (Card c : sorted) {
            counts.merge(c.rank(), 1, Integer::sum);
        }

        List<Rank> grouped = new ArrayList<>(counts.keySet());
        grouped.sort(Comparator.comparing((Rank r) -> counts.get(r)).thenComparing(r -> r).reversed());

        boolean flush = sorted.stream().allMatch(c -> c.suit() == sorted.get(0).suit());
        Rank straightHigh = straightHigh(grouped);

        if (straightHigh != null && flush) {
            return new HandValue(HandCategory.STRAIGHT_FLUSH, List.of(straightHigh), sorted);
        }
        int first = counts.get(grouped.get(0));
        int second = grouped.size() > 1 ? counts.get(grouped.get(1)) : 0;
        if (first == 4) {
            return new HandValue(HandCategory.FOUR_OF_A_KIND, grouped, sorted);
        }
        if (first == 3 && second == 2) {
            return new HandValue(HandCategory.FULL_HOUSE, grouped, sorted);
        }
        if (flush) {
            return new HandValue(HandCategory.FLUSH, grouped, sorted);
        }
        if (straightHigh != null) {
            return new HandValue(HandCategory.STRAIGHT, List.of(straightHigh), sorted);
        }
        if (first == 3) {
            return new HandValue(HandCategory.THREE_OF_A_KIND, grouped, sorted);
        }
        if (first == 2 && second == 2) {
            return new HandValue(HandCategory.TWO_PAIR, grouped, sorted);
        }
        if (first == 2) {
            return new HandValue(HandCategory.ONE_PAIR, grouped, sorted);
        }
        return new HandValue(HandCategory.HIGH_CARD, grouped, sorted);
    }

    private static Rank straightHigh(List<Rank> distinctDesc) {
        if (distinctDesc.size() != 5) {
            return null;
        }
        List<Rank> r = new ArrayList<>(distinctDesc);
        r.sort(Comparator.reverseOrder());
        if (r.get(0).getValue() - r.get(4).getValue() == 4) {
            return r.get(0);
        }
        if (r.get(0) == Rank.ACE && r.get(1) == Rank.FIVE && r.get(4) == Rank.TWO) {
            return Rank.FIVE;
        }
        return null;
    }
}
