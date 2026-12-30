package poker.cards;

/** масть */
public enum Suit {
    CLUBS('c', "♣"),
    DIAMONDS('d', "♦"),
    HEARTS('h', "♥"),
    SPADES('s', "♠");

    private final char letter;
    private final String symbol;

    Suit(char letter, String symbol) {
        this.letter = letter;
        this.symbol = symbol;
    }

    /** буква масти c d h s */
    public char getLetter() {
        return letter;
    }

    /** символ масти */
    public String getSymbol() {
        return symbol;
    }

    /** масть по букве */
    public static Suit fromLetter(char c) {
        char lower = Character.toLowerCase(c);
        for (Suit s : values()) {
            if (s.letter == lower) {
                return s;
            }
        }
        throw new IllegalArgumentException("Неизвестная масть: " + c);
    }
}
