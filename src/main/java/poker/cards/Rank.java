package poker.cards;

/** ранг карты от 2 до туза */
public enum Rank {
    TWO(2, '2'),
    THREE(3, '3'),
    FOUR(4, '4'),
    FIVE(5, '5'),
    SIX(6, '6'),
    SEVEN(7, '7'),
    EIGHT(8, '8'),
    NINE(9, '9'),
    TEN(10, 'T'),
    JACK(11, 'J'),
    QUEEN(12, 'Q'),
    KING(13, 'K'),
    ACE(14, 'A');

    private final int value;
    private final char symbol;

    Rank(int value, char symbol) {
        this.value = value;
        this.symbol = symbol;
    }

    /** числовое значение от 2 до 14 */
    public int getValue() {
        return value;
    }

    /** символ ранга */
    public char getSymbol() {
        return symbol;
    }

    /** ранг по символу */
    public static Rank fromSymbol(char c) {
        char upper = Character.toUpperCase(c);
        for (Rank r : values()) {
            if (r.symbol == upper) {
                return r;
            }
        }
        throw new IllegalArgumentException("Неизвестное достоинство: " + c);
    }
}
