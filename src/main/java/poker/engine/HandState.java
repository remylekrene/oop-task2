package poker.engine;

public interface HandState {

    String name();

    void enter(Hand hand);

    HandState next();

    default boolean isBetting() {
        return true;
    }
}
