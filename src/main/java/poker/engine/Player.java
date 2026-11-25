package poker.engine;

import java.util.ArrayList;
import java.util.List;

import poker.cards.Card;

public class Player {

    private final String name;
    private int chips;

    private final List<Card> holeCards = new ArrayList<>();
    private boolean folded;
    private int bet;
    private int totalBet;

    public Player(String name, int chips) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Пустое имя игрока");
        }
        if (chips < 0) {
            throw new IllegalArgumentException("Отрицательный стек");
        }
        this.name = name;
        this.chips = chips;
    }

    public String getName() {
        return name;
    }

    public int getChips() {
        return chips;
    }

    public List<Card> getHoleCards() {
        return List.copyOf(holeCards);
    }

    public boolean isFolded() {
        return folded;
    }

    public boolean isAllIn() {
        return !folded && chips == 0 && totalBet > 0;
    }

    public boolean canAct() {
        return !folded && chips > 0;
    }

    public int getBet() {
        return bet;
    }

    public int getTotalBet() {
        return totalBet;
    }

    void resetForHand() {
        holeCards.clear();
        folded = false;
        bet = 0;
        totalBet = 0;
    }

    void giveCard(Card card) {
        holeCards.add(card);
    }

    void fold() {
        folded = true;
    }

    void putChips(int amount) {
        if (amount < 0 || amount > chips) {
            throw new IllegalStateException("Нельзя поставить " + amount + " при стеке " + chips);
        }
        chips -= amount;
        bet += amount;
        totalBet += amount;
    }

    void returnChips(int amount) {
        bet -= amount;
        totalBet -= amount;
        chips += amount;
    }

    void resetStreetBet() {
        bet = 0;
    }

    void win(int amount) {
        chips += amount;
    }

    void addChips(int amount) {
        chips += amount;
    }

    @Override
    public String toString() {
        return name + " (" + chips + ")";
    }
}
