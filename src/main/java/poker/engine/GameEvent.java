package poker.engine;

import java.util.List;
import java.util.Map;

import poker.cards.Card;
import poker.eval.HandValue;

/** события которые летят из движка */
public sealed interface GameEvent {

    record HandStarted(int handNumber, String button, Map<String, Integer> stacks) implements GameEvent {
    }

    record BlindPosted(String player, int amount, boolean big) implements GameEvent {
    }

    record HoleCardsDealt(String player, List<Card> cards) implements GameEvent {
    }

    record StreetStarted(String street, List<Card> newCards, List<Card> board) implements GameEvent {
    }

    record PlayerActed(String player, ActionType type, int betAfter, int chipsLeft) implements GameEvent {
    }

    record UncalledBetReturned(String player, int amount) implements GameEvent {
    }

    record CardsShown(String player, List<Card> cards, HandValue value) implements GameEvent {
    }

    record PotAwarded(int potIndex, int amount, List<String> winners, HandValue value) implements GameEvent {
    }

    record HandFinished(int handNumber, Map<String, Integer> stacks) implements GameEvent {
    }

    record PlayerEliminated(String player) implements GameEvent {
    }

    record Rebuy(String player, int amount) implements GameEvent {
    }
}
