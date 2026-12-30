package poker.bots;

import java.util.ArrayList;
import java.util.List;

import poker.cards.Card;
import poker.cards.Rank;
import poker.eval.HandCategory;
import poker.eval.HandEvaluator;
import poker.eval.HandValue;

/** примерная сила руки от 0 до 1 */
public final class HandStrength {

    private static final double[] BASE = {0.10, 0.40, 0.60, 0.72, 0.80, 0.85, 0.92, 0.97, 1.00};

    private HandStrength() {
    }

    /** оценить руку с учетом стола */
    public static double estimate(List<Card> hole, List<Card> board) {
        if (board.isEmpty()) {
            return preflop(hole.get(0), hole.get(1));
        }
        return postflop(hole, board);
    }

    /** префлоп по формуле чена */
    public static double preflop(Card a, Card b) {
        Rank high = a.rank().compareTo(b.rank()) >= 0 ? a.rank() : b.rank();
        Rank low = high == a.rank() ? b.rank() : a.rank();
        double score = chenPoints(high);
        if (high == low) {
            score = Math.max(5, score * 2);
        } else {
            if (a.suit() == b.suit()) {
                score += 2;
            }
            int gap = high.getValue() - low.getValue() - 1;
            score -= switch (gap) {
                case 0 -> 0;
                case 1 -> 1;
                case 2 -> 2;
                case 3 -> 4;
                default -> 5;
            };
            if (gap <= 1 && high.getValue() < Rank.QUEEN.getValue()) {
                score += 1;
            }
        }
        return clamp(score / 20.0);
    }

    private static double chenPoints(Rank r) {
        return switch (r) {
            case ACE -> 10;
            case KING -> 8;
            case QUEEN -> 7;
            case JACK -> 6;
            default -> r.getValue() / 2.0;
        };
    }

    private static double postflop(List<Card> hole, List<Card> board) {
        List<Card> all = new ArrayList<>(hole);
        all.addAll(board);
        HandValue v = HandEvaluator.best(all);
        double s = BASE[v.category().ordinal()];

        if (v.category() == HandCategory.HIGH_CARD || v.category() == HandCategory.ONE_PAIR) {
            s += (v.ranks().get(0).getValue() - 2) / 12.0 * 0.15;
        }

        if (board.size() == 5 && HandEvaluator.best(board).compareTo(v) == 0) {
            s = 0.1;
        }
        return clamp(s);
    }

    private static double clamp(double x) {
        return Math.max(0, Math.min(1, x));
    }
}
