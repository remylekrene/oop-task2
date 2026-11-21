package poker.util;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class EventBus<E> {

    private final List<Consumer<? super E>> listeners = new ArrayList<>();

    public void subscribe(Consumer<? super E> listener) {
        listeners.add(listener);
    }

    public void unsubscribe(Consumer<? super E> listener) {
        listeners.remove(listener);
    }

    public void publish(E event) {
        for (Consumer<? super E> l : listeners) {
            l.accept(event);
        }
    }
}
