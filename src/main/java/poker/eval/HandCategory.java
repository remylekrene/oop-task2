package poker.eval;

/** комбинации от старшей карты до стрит флеша */
public enum HandCategory {
    HIGH_CARD("Старшая карта"),
    ONE_PAIR("Пара"),
    TWO_PAIR("Две пары"),
    THREE_OF_A_KIND("Сет"),
    STRAIGHT("Стрит"),
    FLUSH("Флеш"),
    FULL_HOUSE("Фулл-хаус"),
    FOUR_OF_A_KIND("Каре"),
    STRAIGHT_FLUSH("Стрит-флеш");

    private final String title;

    HandCategory(String title) {
        this.title = title;
    }

    /** название по русски */
    public String getTitle() {
        return title;
    }
}
