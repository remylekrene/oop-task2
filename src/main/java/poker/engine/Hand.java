package poker.engine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import poker.cards.Card;
import poker.cards.Deck;
import poker.eval.HandEvaluator;
import poker.eval.HandValue;
import poker.util.EventBus;

/** одна раздача */
public class Hand {

    private final int number;
    private final List<Player> players;
    private final int button;
    private final int smallBlind;
    private final int bigBlind;
    private final Deck deck;
    private final EventBus<GameEvent> bus;

    private final List<GameEvent> log = new ArrayList<>();
    private final List<Card> board = new ArrayList<>();

    private HandState state;
    private int currentBet;
    private int lastRaiseSize;
    private int current = -1;
    private final Set<Player> actedThisRound = new HashSet<>();

    private final Set<Player> actedSinceFullRaise = new HashSet<>();

    private boolean started;
    private boolean finished;
    private boolean wentToShowdown;
    private int finalPot;
    private final Map<String, Integer> winnings = new LinkedHashMap<>();

    /** создать раздачу */
    public Hand(int number, List<Player> players, int button, int smallBlind, int bigBlind,
                Deck deck, EventBus<GameEvent> bus) {
        if (players.size() < 2 || players.size() > 10) {
            throw new IllegalArgumentException("За столом должно быть от 2 до 10 игроков");
        }
        if (button < 0 || button >= players.size()) {
            throw new IllegalArgumentException("Неправильный баттон: " + button);
        }
        if (smallBlind <= 0 || bigBlind < smallBlind) {
            throw new IllegalArgumentException("Неправильные блайнды");
        }
        Set<String> names = new HashSet<>();
        for (Player p : players) {
            if (p.getChips() <= 0) {
                throw new IllegalArgumentException("У игрока " + p.getName() + " нет фишек");
            }
            if (!names.add(p.getName())) {
                throw new IllegalArgumentException("Два игрока с именем " + p.getName());
            }
        }
        this.number = number;
        this.players = List.copyOf(players);
        this.button = button;
        this.smallBlind = smallBlind;
        this.bigBlind = bigBlind;
        this.deck = Objects.requireNonNull(deck);
        this.bus = bus != null ? bus : new EventBus<>();
    }

    /** начать раздачу */
    public void start() {
        if (started) {
            throw new IllegalStateException("Раздача уже начата");
        }
        started = true;
        for (Player p : players) {
            p.resetForHand();
        }
        emit(new GameEvent.HandStarted(number, players.get(button).getName(), stacks()));
        state = new Streets.PreFlop();
        state.enter(this);
        if (current < 0) {

            endBettingRound();
        }
    }

    /** сделать ход */
    public void act(Player player, Action action) {
        if (!started || finished) {
            throw new IllegalActionException("Раздача не идёт");
        }
        Player cur = currentPlayer();
        if (player != cur) {
            throw new IllegalActionException("Сейчас ходит " + cur.getName() + ", а не " + player.getName());
        }
        int toCall = currentBet - player.getBet();
        switch (action.type()) {
            case FOLD -> player.fold();
            case CHECK -> {
                if (toCall > 0) {
                    throw new IllegalActionException("Нельзя сказать чек: нужно уравнять " + toCall);
                }
            }
            case CALL -> {
                if (toCall == 0) {
                    throw new IllegalActionException("Уравнивать нечего, можно сказать чек");
                }
                player.putChips(Math.min(toCall, player.getChips()));
            }
            case RAISE -> raise(player, action.amount());
            case ALL_IN -> allIn(player);
        }
        actedThisRound.add(player);
        actedSinceFullRaise.add(player);
        emit(new GameEvent.PlayerActed(player.getName(), action.type(), player.getBet(), player.getChips()));
        afterAction();
    }

    private void raise(Player p, int to) {
        if (!canRaise(p)) {
            throw new IllegalActionException("Повышать сейчас нельзя");
        }
        int max = p.getBet() + p.getChips();
        int min = minRaiseTo();
        if (to > max) {
            throw new IllegalActionException("Не хватает фишек: можно максимум до " + max);
        }
        if (to <= currentBet) {
            throw new IllegalActionException("Повышение должно быть больше текущей ставки " + currentBet);
        }
        if (to < min && to != max) {
            throw new IllegalActionException("Минимальное повышение - до " + min);
        }
        doRaise(p, to);
    }

    private void allIn(Player p) {
        if (p.getChips() == 0) {
            throw new IllegalActionException("Фишек нет");
        }
        int to = p.getBet() + p.getChips();
        if (to > currentBet) {
            if (!canRaise(p)) {
                throw new IllegalActionException("Можно только уравнять или сбросить");
            }
            doRaise(p, to);
        } else {
            p.putChips(p.getChips());
        }
    }

    private void doRaise(Player p, int to) {
        int size = to - currentBet;
        p.putChips(to - p.getBet());
        if (size >= lastRaiseSize) {

            lastRaiseSize = size;
            actedSinceFullRaise.clear();
        }
        currentBet = to;
    }

    private boolean canRaise(Player p) {
        return !actedSinceFullRaise.contains(p) && p.getChips() > currentBet - p.getBet();
    }

    private void afterAction() {
        if (playersInHand() == 1) {
            finishWithoutShowdown();
            return;
        }
        int next = bettingNeeded() ? findFrom(current + 1) : -1;
        if (next >= 0) {
            current = next;
        } else {
            endBettingRound();
        }
    }

    private void endBettingRound() {
        current = -1;
        returnUncalledBet();
        for (Player p : players) {
            p.resetStreetBet();
        }
        currentBet = 0;

        while (!finished && current < 0) {
            state = state.next();
            state.enter(this);
        }
    }

    void postBlinds() {
        int sb;
        int bb;
        if (players.size() == 2) {

            sb = button;
            bb = next(button);
        } else {
            sb = next(button);
            bb = next(sb);
        }
        postBlind(players.get(sb), smallBlind, false);
        postBlind(players.get(bb), bigBlind, true);
        currentBet = bigBlind;
        lastRaiseSize = bigBlind;
    }

    private void postBlind(Player p, int amount, boolean big) {
        int real = Math.min(amount, p.getChips());
        p.putChips(real);
        emit(new GameEvent.BlindPosted(p.getName(), real, big));
    }

    int preflopFirstToAct() {
        if (players.size() == 2) {
            return button;
        }
        return (button + 3) % players.size();
    }

    int postflopFirstToAct() {
        return next(button);
    }

    void dealHoleCards() {

        for (int round = 0; round < 2; round++) {
            for (int i = 1; i <= players.size(); i++) {
                players.get((button + i) % players.size()).giveCard(deck.deal());
            }
        }
        for (int i = 1; i <= players.size(); i++) {
            Player p = players.get((button + i) % players.size());
            emit(new GameEvent.HoleCardsDealt(p.getName(), p.getHoleCards()));
        }
    }

    void dealBoard(String street, int count) {
        deck.deal();
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            cards.add(deck.deal());
        }
        board.addAll(cards);
        emit(new GameEvent.StreetStarted(street, cards, List.copyOf(board)));
    }

    void openBetting(int first, boolean newStreet) {
        if (newStreet) {
            currentBet = 0;
        }
        lastRaiseSize = bigBlind;
        actedThisRound.clear();
        actedSinceFullRaise.clear();
        current = bettingNeeded() ? findFrom(first) : -1;
    }

    void showdown() {
        wentToShowdown = true;
        List<Player> inHand = fromLeftOfButton(players.stream().filter(p -> !p.isFolded()).toList());
        Map<Player, HandValue> values = new HashMap<>();
        for (Player p : inHand) {
            List<Card> seven = new ArrayList<>(p.getHoleCards());
            seven.addAll(board);
            HandValue v = HandEvaluator.best(seven);
            values.put(p, v);
            emit(new GameEvent.CardsShown(p.getName(), p.getHoleCards(), v));
        }
        List<Pot> pots = PotCalculator.calculate(players);
        finalPot = pots.stream().mapToInt(Pot::amount).sum();
        for (int i = 0; i < pots.size(); i++) {
            Pot pot = pots.get(i);
            HandValue best = pot.eligible().stream().map(values::get).max(HandValue.COMPARATOR).orElseThrow();
            List<Player> winners = fromLeftOfButton(pot.eligible().stream()
                    .filter(p -> values.get(p).compareTo(best) == 0).toList());

            int share = pot.amount() / winners.size();
            int rest = pot.amount() % winners.size();
            for (int k = 0; k < winners.size(); k++) {
                int amount = share + (k < rest ? 1 : 0);
                winners.get(k).win(amount);
                winnings.merge(winners.get(k).getName(), amount, Integer::sum);
            }
            emit(new GameEvent.PotAwarded(i, pot.amount(), winners.stream().map(Player::getName).toList(), best));
        }
        finish();
    }

    private void finishWithoutShowdown() {
        returnUncalledBet();
        Player winner = players.stream().filter(p -> !p.isFolded()).findFirst().orElseThrow();
        int amount = players.stream().mapToInt(Player::getTotalBet).sum();
        winner.win(amount);
        winnings.merge(winner.getName(), amount, Integer::sum);
        finalPot = amount;
        emit(new GameEvent.PotAwarded(0, amount, List.of(winner.getName()), null));
        finish();
    }

    private void finish() {
        finished = true;
        current = -1;
        emit(new GameEvent.HandFinished(number, stacks()));
    }

    private void returnUncalledBet() {
        List<Player> byBet = new ArrayList<>(players);
        byBet.sort(Comparator.comparingInt(Player::getBet).reversed());
        Player top = byBet.get(0);
        int diff = top.getBet() - byBet.get(1).getBet();
        if (diff > 0) {
            top.returnChips(diff);
            emit(new GameEvent.UncalledBetReturned(top.getName(), diff));
        }
    }

    private boolean needsToAct(Player p) {
        return p.canAct() && (!actedThisRound.contains(p) || p.getBet() < currentBet);
    }

    private boolean bettingNeeded() {
        List<Player> canAct = players.stream().filter(Player::canAct).toList();
        if (canAct.size() >= 2) {
            return true;
        }
        return canAct.size() == 1 && canAct.get(0).getBet() < currentBet;
    }

    private int findFrom(int start) {
        for (int i = 0; i < players.size(); i++) {
            int idx = (start + i) % players.size();
            if (needsToAct(players.get(idx))) {
                return idx;
            }
        }
        return -1;
    }

    private int next(int index) {
        return (index + 1) % players.size();
    }

    private List<Player> fromLeftOfButton(List<Player> list) {
        List<Player> sorted = new ArrayList<>(list);
        int n = players.size();
        sorted.sort(Comparator.comparingInt(p -> (players.indexOf(p) - button - 1 + n) % n));
        return sorted;
    }

    private Map<String, Integer> stacks() {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (Player p : players) {
            map.put(p.getName(), p.getChips());
        }
        return map;
    }

    private void emit(GameEvent e) {
        log.add(e);
        bus.publish(e);
    }

    /** чья сейчас очередь */
    public Player currentPlayer() {
        return current < 0 ? null : players.get(current);
    }

    /** какие ходы сейчас можно сделать */
    public Set<ActionType> legalActions() {
        Player p = currentPlayer();
        if (p == null) {
            return EnumSet.noneOf(ActionType.class);
        }
        Set<ActionType> result = EnumSet.of(ActionType.FOLD);
        int toCall = currentBet - p.getBet();
        result.add(toCall == 0 ? ActionType.CHECK : ActionType.CALL);
        int stack = p.getBet() + p.getChips();
        if (canRaise(p) && stack >= minRaiseTo()) {
            result.add(ActionType.RAISE);
        }
        if (stack <= currentBet || canRaise(p)) {
            result.add(ActionType.ALL_IN);
        }
        return result;
    }

    /** данные стола для текущего игрока */
    public PlayerView viewForCurrent() {
        Player p = currentPlayer();
        if (p == null) {
            throw new IllegalStateException("Сейчас никто не ходит");
        }
        return new PlayerView(p.getName(), p.getHoleCards(), board, state.name(), p.getChips(), p.getBet(),
                Math.min(currentBet - p.getBet(), p.getChips()), pot(), minRaiseTo(), p.getBet() + p.getChips(),
                bigBlind, playersInHand(), legalActions());
    }

    /** минимальный рейз */
    public int minRaiseTo() {
        return currentBet + lastRaiseSize;
    }

    /** текущая ставка на улице */
    public int getCurrentBet() {
        return currentBet;
    }

    /** сколько в банке */
    public int pot() {
        return finished ? finalPot : players.stream().mapToInt(Player::getTotalBet).sum();
    }

    /** сколько игроков еще в игре */
    public int playersInHand() {
        return (int) players.stream().filter(p -> !p.isFolded()).count();
    }

    /** список банков */
    public List<Pot> pots() {
        return PotCalculator.calculate(players);
    }

    /** результат раздачи */
    public HandResult getResult() {
        if (!finished) {
            throw new IllegalStateException("Раздача ещё идёт");
        }
        return new HandResult(number, finalPot, wentToShowdown, winnings);
    }

    /** закончилась ли раздача */
    public boolean isFinished() {
        return finished;
    }

    /** номер раздачи */
    public int getNumber() {
        return number;
    }

    /** какая сейчас улица */
    public String getStreetName() {
        return state == null ? "-" : state.name();
    }

    /** карты на столе */
    public List<Card> getBoard() {
        return List.copyOf(board);
    }

    /** игроки */
    public List<Player> getPlayers() {
        return players;
    }

    /** игрок на баттоне */
    public Player getButtonPlayer() {
        return players.get(button);
    }

    /** все события раздачи */
    public List<GameEvent> getEvents() {
        return List.copyOf(log);
    }
}
