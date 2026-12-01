package poker.app;

import java.util.Random;
import java.util.Scanner;

import poker.bots.PassiveBot;
import poker.bots.RandomBot;
import poker.engine.IllegalActionException;
import poker.engine.PokerGame;

public class Main {

    public static void main(String[] args) {
        String mode = args.length > 0 ? args[0] : "bots";
        long seed = args.length > 1 ? Long.parseLong(args[1]) : 42;
        int hands = args.length > 2 ? Integer.parseInt(args[2]) : 10;

        PokerGame game = new PokerGame(seed, 5, 10);
        Random botRandom = new Random(seed * 31 + 7);
        if (mode.equals("human")) {
            Scanner in = new Scanner(System.in);
            game.addPlayer("Вы", 1000, new HumanStrategy(in, System.out));
            game.addPlayer("Боб", 1000, new RandomBot(botRandom));
            game.addPlayer("Алиса", 1000, new PassiveBot());
            game.addPlayer("Ева", 1000, new RandomBot(botRandom));
            game.events().subscribe(new ConsolePrinter(System.out, "Вы"));
            hands = Integer.MAX_VALUE;
        } else {
            game.addPlayer("Боб", 1000, new RandomBot(botRandom));
            game.addPlayer("Алиса", 1000, new PassiveBot());
            game.addPlayer("Ева", 1000, new RandomBot(botRandom));
            game.addPlayer("Дэн", 1000, new RandomBot(botRandom));
            game.events().subscribe(new ConsolePrinter(System.out, null));
        }

        System.out.println("Техасский холдем, зерно " + seed + ", блайнды 5/10");
        try {
            game.play(hands);
        } catch (IllegalActionException e) {

            System.out.println("Недопустимый ход: " + e.getMessage());
        }
        System.out.println();
        System.out.println("Сыграно раздач: " + game.getResults().size());
        System.out.println("Стеки: " + game.stacks());
    }
}
