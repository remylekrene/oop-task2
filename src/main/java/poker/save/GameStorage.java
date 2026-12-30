package poker.save;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import poker.cards.Card;
import poker.engine.Action;
import poker.engine.GameEvent;
import poker.engine.Hand;
import poker.engine.IllegalActionException;
import poker.engine.Player;
import poker.engine.PokerGame;
import poker.engine.Strategy;

/** сохранение и загрузка партии в json */
public class GameStorage {

    private final ObjectMapper mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    /** результат загрузки игры */
    public record LoadedGame(PokerGame game, GameRecorder recorder, TableConfig config) {
    }

    /** собрать объект сохранения из текущей игры */
    public SavedGame snapshot(TableConfig config, PokerGame game, GameRecorder recorder) {
        Hand h = game.getCurrentHand();
        List<String> board = h == null ? List.of() : h.getBoard().stream().map(Card::toString).toList();
        int pot = h == null ? 0 : h.pot();
        return new SavedGame(SavedGame.CURRENT_VERSION, config, recorder.getActions(),
                game.getHandNumber(), game.stacks(), board, pot);
    }

    /** в json строку */
    public String toJson(SavedGame saved) {
        try {
            return mapper.writeValueAsString(saved);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Не удалось сериализовать", e);
        }
    }

    /** из json строки */
    public SavedGame fromJson(String json) throws SaveFormatException {
        SavedGame saved;
        try {
            saved = mapper.readValue(json, SavedGame.class);
        } catch (JsonProcessingException e) {

            throw new SaveFormatException("Файл не похож на сохранение партии: " + e.getOriginalMessage(), e);
        }
        if (saved.version() != SavedGame.CURRENT_VERSION) {
            throw new SaveFormatException("Неподдерживаемая версия файла: " + saved.version());
        }
        if (saved.config() == null || saved.config().seats().size() < 2) {
            throw new SaveFormatException("В сохранении нет настроек стола");
        }
        return saved;
    }

    /** записать в файл */
    public void save(SavedGame saved, Path file) throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(file, toJson(saved), StandardCharsets.UTF_8);
    }

    /** прочитать из файла */
    public SavedGame read(Path file) throws IOException, SaveFormatException {
        return fromJson(Files.readString(file, StandardCharsets.UTF_8));
    }

    /** загружает игру прогоняя ходы заново */
    @SafeVarargs
    public final LoadedGame restore(SavedGame saved, Strategy human, Consumer<GameEvent>... listeners)
            throws SaveFormatException {
        PokerGame game;
        try {
            game = saved.config().createGame(human);
        } catch (IllegalArgumentException e) {
            throw new SaveFormatException("Неправильные настройки стола: " + e.getMessage(), e);
        }
        GameRecorder recorder = new GameRecorder();
        game.events().subscribe(recorder);
        for (Consumer<GameEvent> l : listeners) {
            game.events().subscribe(l);
        }

        int step = 0;
        try {
            for (ActionRecord r : saved.actions()) {
                step++;
                Hand h = game.getCurrentHand();
                if (h == null || h.isFinished()) {
                    h = game.startHand();
                }
                if (h.getNumber() != r.hand()) {
                    throw new SaveFormatException("Ход " + step + ": ожидалась раздача " + h.getNumber()
                            + ", а в журнале " + r.hand());
                }
                Player p = h.currentPlayer();
                if (!p.getName().equals(r.player())) {
                    throw new SaveFormatException("Ход " + step + ": сейчас ходит " + p.getName()
                            + ", а в журнале " + r.player());
                }
                Action recorded = r.toAction();
                Strategy s = game.strategyOf(p);
                if (s.isBot()) {
                    Action botAction = s.decide(h.viewForCurrent());
                    if (!botAction.equals(recorded)) {
                        throw new SaveFormatException("Ход " + step + ": бот " + p.getName() + " делает "
                                + botAction + ", а в журнале " + recorded);
                    }
                }
                h.act(p, recorded);
            }

            while (game.getHandNumber() < saved.handNumber()) {
                Hand h = game.getCurrentHand();
                if (h != null && !h.isFinished()) {
                    break;
                }
                game.startHand();
            }
        } catch (IllegalActionException | IllegalStateException | IllegalArgumentException e) {
            throw new SaveFormatException("Ход " + step + " из журнала недопустим: " + e.getMessage(), e);
        }
        checkSnapshot(saved, game);
        return new LoadedGame(game, recorder, saved.config());
    }

    private void checkSnapshot(SavedGame saved, PokerGame game) throws SaveFormatException {
        if (game.getHandNumber() != saved.handNumber()) {
            throw new SaveFormatException("После повтора раздача " + game.getHandNumber()
                    + ", а сохранена " + saved.handNumber());
        }
        Map<String, Integer> stacks = game.stacks();
        if (!stacks.equals(saved.stacks())) {
            throw new SaveFormatException("Стеки после повтора " + stacks + " не совпадают с сохранёнными "
                    + saved.stacks());
        }
        Hand h = game.getCurrentHand();
        List<String> board = h == null ? List.of() : h.getBoard().stream().map(Card::toString).toList();
        if (!board.equals(saved.board())) {
            throw new SaveFormatException("Карты на столе не совпадают: " + board + " и " + saved.board());
        }
        int pot = h == null ? 0 : h.pot();
        if (pot != saved.pot()) {
            throw new SaveFormatException("Банк не совпадает: " + pot + " и " + saved.pot());
        }
    }
}
