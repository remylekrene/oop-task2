package poker.app;

import java.io.PrintStream;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import poker.cards.Card;
import poker.engine.ActionType;
import poker.engine.GameEvent;

public class ConsolePrinter implements Consumer<GameEvent> {

    private final PrintStream out;
    private final String showOnly;

    public ConsolePrinter(PrintStream out, String showOnly) {
        this.out = out;
        this.showOnly = showOnly;
    }

    @Override
    public void accept(GameEvent event) {
        switch (event) {
            case GameEvent.HandStarted e -> {
                out.println();
                out.println("===== Раздача #" + e.handNumber() + ", баттон: " + e.button() + " =====");
                out.println("Стеки: " + stacks(e.stacks()));
            }
            case GameEvent.BlindPosted e ->
                    out.println(e.player() + " ставит " + (e.big() ? "большой" : "малый") + " блайнд " + e.amount());
            case GameEvent.HoleCardsDealt e -> {
                if (showOnly == null || showOnly.equals(e.player())) {
                    out.println(e.player() + " получает " + cards(e.cards()));
                }
            }
            case GameEvent.StreetStarted e ->
                    out.println("--- " + e.street() + ": " + cards(e.newCards()) + "   стол: " + cards(e.board()));
            case GameEvent.PlayerActed e -> {
                String text = switch (e.type()) {
                    case FOLD, CHECK -> e.type().getTitle();
                    case CALL, RAISE, ALL_IN -> e.type().getTitle() + " " + e.betAfter();
                };
                out.println("   " + e.player() + ": " + text + (e.chipsLeft() == 0 && e.type() != ActionType.FOLD
                        ? " (фишек не осталось)" : ""));
            }
            case GameEvent.UncalledBetReturned e ->
                    out.println("   " + e.player() + " получает назад неуравненные " + e.amount());
            case GameEvent.CardsShown e ->
                    out.println("   " + e.player() + " показывает " + cards(e.cards()) + " - " + e.value().describe());
            case GameEvent.PotAwarded e -> {
                String potName = e.potIndex() == 0 ? "Основной банк" : "Побочный банк #" + e.potIndex();
                String how = e.value() == null ? " (остальные сбросили)" : " с комбинацией " + e.value().describe();
                out.println(potName + " " + e.amount() + " -> " + String.join(", ", e.winners()) + how);
            }
            case GameEvent.HandFinished e -> out.println("Итог: " + stacks(e.stacks()));
            case GameEvent.PlayerEliminated e -> out.println("*** " + e.player() + " выбывает из игры ***");
            case GameEvent.Rebuy e -> out.println("*** " + e.player() + " докупает " + e.amount() + " фишек ***");
        }
    }

    private static String cards(List<Card> cards) {
        return cards.stream().map(Card::pretty).collect(Collectors.joining(" "));
    }

    private static String stacks(Map<String, Integer> stacks) {
        return stacks.entrySet().stream().map(en -> en.getKey() + "=" + en.getValue())
                .collect(Collectors.joining(", "));
    }
}
