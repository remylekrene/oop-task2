package poker.engine;

/** типы ходов */
public enum ActionType {

    FOLD("сброс"),

    CHECK("чек"),

    CALL("уравнивает"),

    RAISE("ставит/повышает до"),

    ALL_IN("ва-банк");

    private final String title;

    ActionType(String title) {
        this.title = title;
    }

    /** название хода */
    public String getTitle() {
        return title;
    }
}
