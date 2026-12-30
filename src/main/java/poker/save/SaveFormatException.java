package poker.save;

/** ошибка чтения сохранения */
public class SaveFormatException extends Exception {

    /** с текстом */
    public SaveFormatException(String message) {
        super(message);
    }

    /** с текстом и причиной */
    public SaveFormatException(String message, Throwable cause) {
        super(message, cause);
    }
}
