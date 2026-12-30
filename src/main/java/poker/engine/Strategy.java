package poker.engine;

/** логика принятия хода */
@FunctionalInterface
public interface Strategy {

    /** выбрать ход */
    Action decide(PlayerView view);

    /** название */
    default String title() {
        return getClass().getSimpleName();
    }

    /** бот это или человек */
    default boolean isBot() {
        return true;
    }
}
