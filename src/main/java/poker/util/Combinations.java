package poker.util;

import java.util.ArrayList;
import java.util.List;

/** перебор сочетаний */
public final class Combinations {

    private Combinations() {
    }

    /** все сочетания по k штук из списка */
    public static <T> List<List<T>> choose(List<? extends T> items, int k) {
        if (k < 0 || k > items.size()) {
            throw new IllegalArgumentException("Нельзя выбрать " + k + " из " + items.size());
        }
        List<List<T>> result = new ArrayList<>();
        collect(items, k, 0, new ArrayList<>(), result);
        return result;
    }

    private static <T> void collect(List<? extends T> items, int k, int from, List<T> current, List<List<T>> result) {
        if (current.size() == k) {
            result.add(List.copyOf(current));
            return;
        }
        for (int i = from; i < items.size(); i++) {
            current.add(items.get(i));
            collect(items, k, i + 1, current, result);
            current.remove(current.size() - 1);
        }
    }
}
