package poker.engine;

/** улицы - префлоп флоп терн ривер вскрытие */
public final class Streets {

    private Streets() {
    }

    public static final class PreFlop implements HandState {
        @Override
        public String name() {
            return "Префлоп";
        }

        @Override
        public void enter(Hand hand) {
            hand.postBlinds();
            hand.dealHoleCards();
            hand.openBetting(hand.preflopFirstToAct(), false);
        }

        @Override
        public HandState next() {
            return new Flop();
        }
    }

    public static final class Flop implements HandState {
        @Override
        public String name() {
            return "Флоп";
        }

        @Override
        public void enter(Hand hand) {
            hand.dealBoard(name(), 3);
            hand.openBetting(hand.postflopFirstToAct(), true);
        }

        @Override
        public HandState next() {
            return new Turn();
        }
    }

    public static final class Turn implements HandState {
        @Override
        public String name() {
            return "Тёрн";
        }

        @Override
        public void enter(Hand hand) {
            hand.dealBoard(name(), 1);
            hand.openBetting(hand.postflopFirstToAct(), true);
        }

        @Override
        public HandState next() {
            return new River();
        }
    }

    public static final class River implements HandState {
        @Override
        public String name() {
            return "Ривер";
        }

        @Override
        public void enter(Hand hand) {
            hand.dealBoard(name(), 1);
            hand.openBetting(hand.postflopFirstToAct(), true);
        }

        @Override
        public HandState next() {
            return new Showdown();
        }
    }

    public static final class Showdown implements HandState {
        @Override
        public String name() {
            return "Вскрытие";
        }

        @Override
        public void enter(Hand hand) {
            hand.showdown();
        }

        @Override
        public HandState next() {
            return null;
        }

        @Override
        public boolean isBetting() {
            return false;
        }
    }
}
