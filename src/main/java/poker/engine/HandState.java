package poker.engine;

/** улица раздачи */
public interface HandState {

    /** название */
    String name();

    /** что происходит при входе */
    void enter(Hand hand);

    /** следующая улица */
    HandState next();

    /** торгуются ли здесь */
    default boolean isBetting() {
        return true;
    }
}
