package poker.engine;

/** кидается при недопустимом ходе */
public class IllegalActionException extends RuntimeException {

    /** с текстом ошибки */
    public IllegalActionException(String message) {
        super(message);
    }
}
