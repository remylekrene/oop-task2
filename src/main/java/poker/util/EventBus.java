package poker.util;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** простая шина событий */
public class EventBus<E> {

    private final List<Consumer<? super E>> listeners = new ArrayList<>();

    /** добавить слушателя */
    public void subscribe(Consumer<? super E> listener) {
        listeners.add(listener);
    }

    /** убрать слушателя */
    public void unsubscribe(Consumer<? super E> listener) {
        listeners.remove(listener);
    }

    /** отправить событие всем */
    public void publish(E event) {
        for (Consumer<? super E> l : listeners) {
            l.accept(event);
        }
    }
}
