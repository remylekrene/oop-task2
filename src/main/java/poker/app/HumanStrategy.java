package poker.app;

import java.io.PrintStream;
import java.util.Scanner;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import poker.cards.Card;
import poker.engine.Action;
import poker.engine.ActionType;
import poker.engine.PlayerView;
import poker.engine.Strategy;

public class HumanStrategy implements Strategy {

    public static class QuitException extends RuntimeException {

        public QuitException() {
            super("Игрок вышел из игры");
        }
    }

    private final Scanner in;
    private final PrintStream out;
    private final Consumer<String> onSave;

    public HumanStrategy(Scanner in, PrintStream out, Consumer<String> onSave) {
        this.in = in;
        this.out = out;
        this.onSave = onSave;
    }

    @Override
    public Action decide(PlayerView v) {
        out.println();
        out.println(">> Ваш ход (" + v.street() + "). Карты: " + v.holeCards().stream().map(Card::pretty)
                .collect(Collectors.joining(" ")) + "   стол: " + v.board().stream().map(Card::pretty)
                .collect(Collectors.joining(" ")));
        out.println(">> Фишки: " + v.chips() + ", ваша ставка: " + v.bet() + ", банк: " + v.pot()
                + ", уравнять: " + v.toCall());
        StringBuilder hint = new StringBuilder(">> Команды:");
        if (v.can(ActionType.FOLD)) {
            hint.append(" f - сброс;");
        }
        if (v.can(ActionType.CHECK)) {
            hint.append(" k - чек;");
        }
        if (v.can(ActionType.CALL)) {
            hint.append(" c - уравнять ").append(v.toCall()).append(";");
        }
        if (v.can(ActionType.RAISE)) {
            hint.append(" r N - повысить до N (от ").append(v.minRaiseTo()).append(" до ")
                    .append(v.maxRaiseTo()).append(");");
        }
        if (v.can(ActionType.ALL_IN)) {
            hint.append(" a - ва-банк;");
        }
        hint.append(" s файл - сохранить; q - выйти");
        while (true) {
            out.println(hint);
            out.print("> ");
            if (!in.hasNextLine()) {
                throw new QuitException();
            }
            String line = in.nextLine().trim();
            if (line.equalsIgnoreCase("q")) {
                throw new QuitException();
            }
            if (line.toLowerCase().startsWith("s")) {
                String file = line.length() > 1 ? line.substring(1).trim() : "";
                if (onSave != null) {
                    onSave.accept(file.isEmpty() ? "poker-save.json" : file);
                }
                continue;
            }
            Action a = parse(line.toLowerCase());
            if (a == null) {
                out.println("Не понял команду");
            } else if (!v.can(a.type())) {
                out.println("Сейчас так нельзя");
            } else if (a.type() == ActionType.RAISE && (a.amount() < v.minRaiseTo() || a.amount() > v.maxRaiseTo())) {
                out.println("Повысить можно от " + v.minRaiseTo() + " до " + v.maxRaiseTo());
            } else {
                return a;
            }
        }
    }

    private static Action parse(String line) {
        if (line.isEmpty()) {
            return null;
        }
        String[] parts = line.split("\\s+");
        try {
            return switch (parts[0]) {
                case "f" -> Action.fold();
                case "k" -> Action.check();
                case "c" -> Action.call();
                case "a" -> Action.allIn();
                case "r" -> parts.length == 2 ? Action.raiseTo(Integer.parseInt(parts[1])) : null;
                default -> null;
            };
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Override
    public String title() {
        return "human";
    }

    @Override
    public boolean isBot() {
        return false;
    }
}
