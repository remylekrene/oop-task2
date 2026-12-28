package poker.eval;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import poker.cards.Card;
import poker.cards.Rank;

class HandEvaluatorTest {

    private static HandValue eval(String cards) {
        return HandEvaluator.best(Card.parseList(cards));
    }

    @Test
    void allCategoriesAreRecognized() {
        assertEquals(HandCategory.STRAIGHT_FLUSH, eval("As Ks Qs Js Ts").category());
        assertEquals(HandCategory.FOUR_OF_A_KIND, eval("9c 9d 9h 9s 2c").category());
        assertEquals(HandCategory.FULL_HOUSE, eval("Kc Kd Kh 3s 3c").category());
        assertEquals(HandCategory.FLUSH, eval("2h 7h 9h Jh Kh").category());
        assertEquals(HandCategory.STRAIGHT, eval("5c 6d 7h 8s 9c").category());
        assertEquals(HandCategory.THREE_OF_A_KIND, eval("7c 7d 7h Ks 2c").category());
        assertEquals(HandCategory.TWO_PAIR, eval("7c 7d Kh Ks 2c").category());
        assertEquals(HandCategory.ONE_PAIR, eval("7c 7d Kh Qs 2c").category());
        assertEquals(HandCategory.HIGH_CARD, eval("7c 9d Kh Qs 2c").category());
    }

    @Test
    void wheelIsFiveHighStraight() {
        HandValue wheel = eval("Ac 2d 3h 4s 5c");
        assertEquals(HandCategory.STRAIGHT, wheel.category());
        assertEquals(List.of(Rank.FIVE), wheel.ranks());
        assertTrue(wheel.compareTo(eval("2c 3d 4h 5s 6c")) < 0);

        assertEquals(HandCategory.STRAIGHT, eval("Ac Kd Qh Js Tc").category());
        assertEquals(HandCategory.HIGH_CARD, eval("Kc Ad 2h 3s 4c").category());
    }

    @Test
    void steelWheelIsStraightFlush() {
        assertEquals(HandCategory.STRAIGHT_FLUSH, eval("Ah 2h 3h 4h 5h").category());
    }

    @Test
    void kickerDecides() {
        HandValue aceKing = eval("Ac Ad Kh 7s 2c");
        HandValue aceQueen = eval("Ah As Qh 7d 2d");
        assertTrue(aceKing.compareTo(aceQueen) > 0);
        assertEquals(List.of(Rank.ACE, Rank.KING, Rank.SEVEN, Rank.TWO), aceKing.ranks());
    }

    @Test
    void twoPairComparesHighPairThenLowPairThenKicker() {
        assertTrue(eval("Kc Kd 2h 2s 3c").compareTo(eval("Qc Qd Jh Js Ac")) > 0);
        assertTrue(eval("Kc Kd 5h 5s 3c").compareTo(eval("Kh Ks 4h 4s Ac")) > 0);
        assertTrue(eval("Kc Kd 5h 5s Ac").compareTo(eval("Kh Ks 5d 5c Qc")) > 0);
    }

    @Test
    void fullHouseComparesTripsFirst() {
        assertTrue(eval("3c 3d 3h 2s 2c").compareTo(eval("2h 2d 2s Ac Ad")) > 0);
    }

    @Test
    void flushBeatsStraightAndFullBeatsFlush() {
        HandValue flush = eval("2h 7h 9h Jh Kh");
        HandValue straight = eval("Tc Jd Qh Ks Ac");
        HandValue full = eval("2c 2d 2s 3c 3d");
        assertTrue(flush.compareTo(straight) > 0);
        assertTrue(full.compareTo(flush) > 0);
    }

    @Test
    void bestFiveOfSeven() {

        HandValue v = eval("Ac Ad 2h 7h 9h Jh Kh");
        assertEquals(HandCategory.FLUSH, v.category());
        assertEquals(5, v.cards().size());

        HandValue pairs = eval("Ac Ad Kc Kd Qc Qd 2s");
        assertEquals(List.of(Rank.ACE, Rank.KING, Rank.QUEEN), pairs.ranks());
    }

    @Test
    void boardPlaysMeansTie() {
        HandValue a = eval("2c 3d Ah Kh Qh Jh Th");
        HandValue b = eval("4c 5d Ah Kh Qh Jh Th");
        assertEquals(0, a.compareTo(b));
    }

    @Test
    void wrongNumberOfCardsThrows() {
        assertThrows(IllegalArgumentException.class, () -> eval("Ac Ad Kc Kd"));
        assertThrows(IllegalArgumentException.class, () -> eval("Ac Ad Kc Kd Qc Qd 2s 3s"));
    }

    @Test
    void quadsDecidedByKicker() {
        HandValue kingKicker = eval("As Ac Ad Ah Ks");
        HandValue queenKicker = eval("As Ac Ad Ah Qs");
        assertEquals(HandCategory.FOUR_OF_A_KIND, kingKicker.category());
        assertTrue(kingKicker.compareTo(queenKicker) > 0);
    }

    @Test
    void bestFiveOfSix() {
        HandValue v = eval("2h 5h 7h 9h Jh Kc");
        assertEquals(HandCategory.FLUSH, v.category());
        assertEquals(5, v.cards().size());
    }
}
