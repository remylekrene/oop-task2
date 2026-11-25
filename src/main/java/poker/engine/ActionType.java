package poker.engine;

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

    public String getTitle() {
        return title;
    }
}
