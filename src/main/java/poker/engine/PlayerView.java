package poker.engine;

import java.util.List;
import java.util.Set;

import poker.cards.Card;

/** данные стола для игрока без чужих карт */
public record PlayerView(String name, List<Card> holeCards, List<Card> board, String street,
                         int chips, int bet, int toCall, int pot, int minRaiseTo, int maxRaiseTo,
                         int bigBlind, int playersInHand, Set<ActionType> legal) {

    public PlayerView {
        holeCards = List.copyOf(holeCards);
        board = List.copyOf(board);
        legal = Set.copyOf(legal);
    }

    /** доступно ли действие */
    public boolean can(ActionType type) {
        return legal.contains(type);
    }
}
