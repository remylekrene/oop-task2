package poker.app;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;

import poker.engine.Action;
import poker.engine.Hand;
import poker.engine.IllegalActionException;
import poker.engine.Player;
import poker.engine.PlayerView;
import poker.engine.PokerGame;
import poker.engine.Strategy;
import poker.save.GameRecorder;
import poker.save.GameStorage;
import poker.save.SaveFormatException;
import poker.save.SavedGame;
import poker.save.SeatConfig;
import poker.save.TableConfig;
import poker.stats.ReportWriter;
import poker.stats.StatsCalculator;
import poker.stats.TableRun;
import poker.stats.Tournament;
import poker.stats.TournamentReport;

public class Main {

    private static final GameStorage STORAGE = new GameStorage();

    private static PokerGame game;
    private static TableConfig config;
    private static GameRecorder recorder;

    public static void main(String[] args) {
        String mode = args.length > 0 ? args[0] : "bots";
        try {
            switch (mode) {
                case "bots" -> bots(longArg(args, 1, 42), intArg(args, 2, 10));
                case "human" -> human(longArg(args, 1, 7));
                case "load" -> load(args.length > 1 ? args[1] : "poker-save.json");
                case "replay" -> replay(args.length > 1 ? args[1] : "poker-save.json");
                case "tournament" -> tournament(intArg(args, 1, 1000), intArg(args, 2, 8),
                        intArg(args, 3, Runtime.getRuntime().availableProcessors()), longArg(args, 4, 1));
                default -> System.out.println("Неизвестный режим: " + mode
                        + ". Есть: bots, human, load, replay, tournament");
            }
        } catch (HumanStrategy.QuitException e) {
            System.out.println("Выход из игры.");
        } catch (SaveFormatException e) {
            System.out.println("Сохранение испорчено: " + e.getMessage());
        } catch (IOException e) {
            System.out.println("Ошибка ввода-вывода: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Прервано");
        } catch (IllegalActionException e) {
            System.out.println("Недопустимый ход (ошибка в боте): " + e.getMessage());
        }
    }

    private static void bots(long seed, int hands) {
        config = new TableConfig(seed, 5, 10, 0, List.of(
                new SeatConfig("Бот1", 1000, "tight"),
                new SeatConfig("Бот2", 1000, "normal"),
                new SeatConfig("Бот3", 1000, "loose"),
                new SeatConfig("Бот4", 1000, "maniac")));
        game = config.createGame(null);
        game.events().subscribe(new ConsolePrinter(System.out, null));
        System.out.println("Техасский холдем, зерно " + seed + ", блайнды 5/10");
        game.play(hands);
        System.out.println();
        System.out.println("Стеки: " + game.stacks());
    }

    private static void human(long seed) {
        config = new TableConfig(seed, 5, 10, 0, List.of(
                new SeatConfig("Вы", 1000, SeatConfig.HUMAN),
                new SeatConfig("Бот1", 1000, "normal"),
                new SeatConfig("Бот2", 1000, "tight"),
                new SeatConfig("Бот3", 1000, "loose")));
        game = config.createGame(newHuman());
        recorder = new GameRecorder();
        game.events().subscribe(recorder);
        game.events().subscribe(new ConsolePrinter(System.out, "Вы"));
        System.out.println("Техасский холдем, зерно " + seed + ". Команда сохранения: s файл");
        playToEnd();
    }

    private static void load(String file) throws IOException, SaveFormatException {
        SavedGame saved = STORAGE.read(Path.of(file));
        GameStorage.LoadedGame loaded = STORAGE.restore(saved, newHuman());
        game = loaded.game();
        config = loaded.config();
        recorder = loaded.recorder();
        System.out.println("Партия загружена: раздача #" + game.getHandNumber() + ", ходов в журнале "
                + saved.actions().size() + ", стеки " + game.stacks());
        Hand h = game.getCurrentHand();
        if (h != null && !h.isFinished()) {
            System.out.println("Улица: " + h.getStreetName() + ", на столе: " + h.getBoard() + ", банк: " + h.pot());
        }
        game.events().subscribe(new ConsolePrinter(System.out, "Вы"));
        playToEnd();
    }

    private static void replay(String file) throws IOException, SaveFormatException {
        SavedGame saved = STORAGE.read(Path.of(file));
        System.out.println("Повтор партии из " + file + " (" + saved.actions().size() + " ходов)");

        Strategy fromLog = new Strategy() {
            @Override
            public Action decide(PlayerView view) {
                throw new IllegalStateException("При повторе человек не ходит");
            }

            @Override
            public boolean isBot() {
                return false;
            }
        };
        GameStorage.LoadedGame loaded = STORAGE.restore(saved, fromLog, new ConsolePrinter(System.out, null));
        System.out.println();
        System.out.println("Позиция совпала с сохранённой. Стеки: " + loaded.game().stacks());
    }

    private static void tournament(int hands, int tables, int threads, long seed) throws IOException,
            InterruptedException {
        TableConfig base = new TableConfig(seed, 5, 10, 1000, List.of(
                new SeatConfig("P1", 1000, "random"),
                new SeatConfig("P2", 1000, "tight"),
                new SeatConfig("P3", 1000, "normal"),
                new SeatConfig("P4", 1000, "loose"),
                new SeatConfig("P5", 1000, "maniac")));
        List<TableConfig> configs = Tournament.tables(base, tables);
        System.out.println("Прогон: " + tables + " столов по " + hands + " раздач, 5 ботов, докупка 1000");

        long t1 = System.nanoTime();
        List<TableRun> seq = Tournament.runSequential(configs, hands);
        long seqMs = (System.nanoTime() - t1) / 1_000_000;

        long t2 = System.nanoTime();
        List<TableRun> par = Tournament.runParallel(configs, hands, threads);
        long parMs = (System.nanoTime() - t2) / 1_000_000;

        TournamentReport report = StatsCalculator.report(par);
        System.out.println();
        System.out.print(ReportWriter.toText(report));
        System.out.println();
        System.out.printf("Один поток: %d мс, %d потоков: %d мс, ускорение x%.2f%n",
                seqMs, threads, parMs, parMs == 0 ? 0.0 : (double) seqMs / parMs);
        System.out.println("Результаты однопоточного и параллельного прогона совпадают: " + seq.equals(par));

        Path json = Path.of("tournament-report.json");
        Path txt = Path.of("tournament-report.txt");
        ReportWriter.writeJson(report, json);
        ReportWriter.writeText(report, txt);
        System.out.println("Отчёт записан в " + json.toAbsolutePath() + " и " + txt.toAbsolutePath());
    }

    private static void playToEnd() {
        Hand h = game.getCurrentHand();
        if (h != null) {
            while (!h.isFinished()) {
                Player p = h.currentPlayer();
                Action a = game.strategyOf(p).decide(h.viewForCurrent());
                h.act(p, a);
            }
        }
        while (!game.isOver()) {
            game.playHand();
        }
        System.out.println();
        System.out.println("Игра окончена. Стеки: " + game.stacks());
    }

    private static HumanStrategy newHuman() {
        return new HumanStrategy(new Scanner(System.in), System.out, Main::saveTo);
    }

    private static void saveTo(String file) {
        try {
            STORAGE.save(STORAGE.snapshot(config, game, recorder), Path.of(file));
            System.out.println("Сохранено в " + Path.of(file).toAbsolutePath());
        } catch (IOException e) {
            System.out.println("Не удалось сохранить: " + e.getMessage());
        }
    }

    private static int intArg(String[] args, int i, int def) {
        return args.length > i ? Integer.parseInt(args[i]) : def;
    }

    private static long longArg(String[] args, int i, long def) {
        return args.length > i ? Long.parseLong(args[i]) : def;
    }
}
