package poker.save;

import java.util.List;

import poker.bots.BotFactory;
import poker.engine.PokerGame;
import poker.engine.Strategy;

/** настройки стола для запуска и сохранения */
public record TableConfig(long seed, int smallBlind, int bigBlind, int rebuyStack, List<SeatConfig> seats) {

    public TableConfig {
        seats = List.copyOf(seats);
    }

    /** создать игру по этим настройкам */
    public PokerGame createGame(Strategy human) {
        PokerGame game = new PokerGame(seed, smallBlind, bigBlind);
        game.setRebuyStack(rebuyStack);
        for (int i = 0; i < seats.size(); i++) {
            SeatConfig s = seats.get(i);
            Strategy strategy;
            if (s.isHuman()) {
                if (human == null) {
                    throw new IllegalArgumentException("За столом есть человек, а стратегия для него не задана");
                }
                strategy = human;
            } else {
                strategy = BotFactory.create(s.strategy(), seed, i);
            }
            game.addPlayer(s.name(), s.chips(), strategy);
        }
        return game;
    }

    /** те же настройки но с другим seed */
    public TableConfig withSeed(long newSeed) {
        return new TableConfig(newSeed, smallBlind, bigBlind, rebuyStack, seats);
    }
}
