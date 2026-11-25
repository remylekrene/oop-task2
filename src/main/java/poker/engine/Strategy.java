package poker.engine;

@FunctionalInterface
public interface Strategy {

    Action decide(PlayerView view);

    default String title() {
        return getClass().getSimpleName();
    }
}
