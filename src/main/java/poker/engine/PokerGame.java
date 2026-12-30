package poker.engine;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import poker.cards.Deck;
import poker.util.EventBus;

/** покерный стол на много раздач */
public class PokerGame {

    private final long seed;
    private final Random random;
    private final int smallBlind;
    private final int bigBlind;
    private final List<Player> seats = new ArrayList<>();
    private final Map<Player, Strategy> strategies = new LinkedHashMap<>();
    private final EventBus<GameEvent> events = new EventBus<>();
    private final List<HandResult> results = new ArrayList<>();
    private final Set<Player> eliminated = new HashSet<>();
    private final Map<String, Integer> rebuys = new LinkedHashMap<>();
    private int rebuyStack;

    private int button = -1;
    private int handNumber;
    private Hand currentHand;

    /** создать игру с seed и блайндами */
    public PokerGame(long seed, int smallBlind, int bigBlind) {
        if (smallBlind <= 0 || bigBlind < smallBlind) {
            throw new IllegalArgumentException("Неправильные блайнды");
        }
        this.seed = seed;
        this.random = new Random(seed);
        this.smallBlind = smallBlind;
        this.bigBlind = bigBlind;

        events.subscribe(e -> {
            if (e instanceof GameEvent.HandFinished) {
                results.add(currentHand.getResult());
            }
        });
    }

    /** добавить игрока */
    public Player addPlayer(String name, int chips, Strategy strategy) {
        if (handNumber > 0) {
            throw new IllegalStateException("Игра уже идёт");
        }
        if (findPlayer(name) != null) {
            throw new IllegalArgumentException("Имя уже занято: " + name);
        }
        Player p = new Player(name, chips);
        seats.add(p);
        strategies.put(p, strategy);
        return p;
    }

    /** начать следующую раздачу */
    public Hand startHand() {
        if (currentHand != null && !currentHand.isFinished()) {
            throw new IllegalStateException("Предыдущая раздача ещё не закончена");
        }
        doRebuys();
        checkEliminations();
        if (isOver()) {
            throw new IllegalStateException("Игра окончена");
        }

        do {
            button = (button + 1) % seats.size();
        } while (seats.get(button).getChips() == 0);

        List<Player> active = new ArrayList<>();
        int buttonInActive = 0;
        for (Player p : seats) {
            if (p.getChips() > 0) {
                if (p == seats.get(button)) {
                    buttonInActive = active.size();
                }
                active.add(p);
            }
        }
        handNumber++;
        currentHand = new Hand(handNumber, active, buttonInActive, smallBlind, bigBlind,
                Deck.shuffled(random), events);
        currentHand.start();
        return currentHand;
    }

    /** доиграть одну раздачу до конца */
    public HandResult playHand() {
        Hand hand = startHand();
        while (!hand.isFinished()) {
            Player p = hand.currentPlayer();
            Action a = strategies.get(p).decide(hand.viewForCurrent());
            hand.act(p, a);
        }
        checkEliminations();
        return hand.getResult();
    }

    /** сыграть maxHands раздач */
    public List<HandResult> play(int maxHands) {
        List<HandResult> played = new ArrayList<>();
        while (!isOver() && played.size() < maxHands) {
            played.add(playHand());
        }
        return played;
    }

    /** включить докупку при 0 фишек */
    public void setRebuyStack(int stack) {
        if (stack < 0) {
            throw new IllegalArgumentException("Отрицательная докупка");
        }
        this.rebuyStack = stack;
    }

    /** размер докупки */
    public int getRebuyStack() {
        return rebuyStack;
    }

    /** сколько раз кто докупался */
    public Map<String, Integer> getRebuys() {
        return Map.copyOf(rebuys);
    }

    private void doRebuys() {
        if (rebuyStack == 0) {
            return;
        }
        for (Player p : seats) {
            if (p.getChips() == 0) {
                p.addChips(rebuyStack);
                rebuys.merge(p.getName(), 1, Integer::sum);
                events.publish(new GameEvent.Rebuy(p.getName(), rebuyStack));
            }
        }
    }

    private void checkEliminations() {
        if (rebuyStack > 0) {
            return;
        }
        for (Player p : seats) {
            if (p.getChips() == 0 && eliminated.add(p)) {
                events.publish(new GameEvent.PlayerEliminated(p.getName()));
            }
        }
    }

    /** кончилась ли игра */
    public boolean isOver() {
        if (rebuyStack > 0) {
            return false;
        }
        return seats.stream().filter(p -> p.getChips() > 0).count() < 2;
    }

    /** шина событий */
    public EventBus<GameEvent> events() {
        return events;
    }

    /** найти игрока по имени */
    public Player findPlayer(String name) {
        return seats.stream().filter(p -> p.getName().equals(name)).findFirst().orElse(null);
    }

    /** стратегия игрока */
    public Strategy strategyOf(Player player) {
        return strategies.get(player);
    }

    /** все игроки */
    public List<Player> getPlayers() {
        return List.copyOf(seats);
    }

    /** текущая раздача */
    public Hand getCurrentHand() {
        return currentHand;
    }

    /** итоги сыгранных раздач */
    public List<HandResult> getResults() {
        return List.copyOf(results);
    }

    /** номер раздачи */
    public int getHandNumber() {
        return handNumber;
    }

    /** seed игры */
    public long getSeed() {
        return seed;
    }

    /** малый блайнд */
    public int getSmallBlind() {
        return smallBlind;
    }

    /** большой блайнд */
    public int getBigBlind() {
        return bigBlind;
    }

    /** стеки игроков */
    public Map<String, Integer> stacks() {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (Player p : seats) {
            map.put(p.getName(), p.getChips());
        }
        return map;
    }
}
