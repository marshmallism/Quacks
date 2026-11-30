package back;

import java.util.*;

public class QuacksGame {
    public enum Phase {
        FORTUNE, POTION, EVALUATION, END
    }
    ArrayList<Player> players;
    static int NUM_PLAYERS;
    static int round;
    static int currentPlayer;
    static Phase phase;
    static int set;
    static FortuneDeck deck;
    static IngredientsAndRubies supply;
    static HashSet<Player> stoppedPlayers;
    static int explosionLimit;
    static FortuneCard currentFortune;
    static boolean scoresCounted;
    static String lastLog = "";

    public QuacksGame(int numPlayers, int s) {
        NUM_PLAYERS = numPlayers;
        set = s;
        round = 1;
        phase = Phase.FORTUNE;
        currentFortune = null;
        scoresCounted = false;
        deck = new FortuneDeck();
        supply = new IngredientsAndRubies(s);
        stoppedPlayers = new HashSet<>();
        players = new ArrayList<>();
        for (int i = 1; i <= numPlayers; i++) {
            players.add(new Player("Player" + i, s));
        }
    }

    public void startNewRound() {
        if (round >= 9) {
            phase = Phase.END;
            return;
        }
        round++;
        for (Player p : players) {
            p.roundReset();
        }
        phase = Phase.FORTUNE;
        currentFortune = null;
        scoresCounted = false;
    }
    public void handleDraw(int index, Chip c) {
        currentPlayer = index;
        Player p = players.get(currentPlayer);
        lastLog = p.placeInPot(c);
        if (p.getPot().isExploded()) {
            p.explode();
        }
    }
    public void handleEvaluation() {

    }
    public void drawFortune() {
        if (deck.isEmpty()) return;
        currentFortune = deck.nextCard();
        if (currentFortune.getType() == FortuneType.PURPLE) {
            FortuneRule rule = currentFortune.getRule();
            switch (rule) {
                case A_GOOD_START: break;
                case AN_OPPORTUNISTIC_MOMENT: break;
                case RAT_INFESTATION: {
                    for (Player p : players) {
                        p.setRatTails(p.getRatTails()*2);
                    }
                    break;
                }
                case CHOOSE_WISELY: break;
                case YOU_ONLY_GET_TO_CHOOSE_ONE: break;
                case ROLL_THE_DIE: break;
                case BEGINNERS_BONUS: {
                    for (Player p : players) {

                    }
                    break;
                }
                case RATS_ARE_YOUR_FRIENDS: break;
                case WHEEL_AND_DEAL: break;
                case LESS_IS_MORE: break;
                case JUST_IN_TIME: break;
                case THE_POT_IS_FILLING_UP: break;
                case CHARITY: break;
            }
        }
    }
    public ArrayList<Player> getPlayers() {
        return players;
    }

    public IngredientsAndRubies getSupply() {
        return supply;
    }
    public Phase getPhase() {
        return phase;
    }
    public void setPhase(Phase p) {
        phase = p;
    }
    public int getRound() {
        return round;
    }
    public int getSet() {
        return set;
    }
    public FortuneCard getCurrentFortune() {
        return currentFortune;
    }
    public boolean isScoresCounted() {
        return scoresCounted;
    }
    public void setScoresCounted(boolean b) {
        scoresCounted = b;
    }
    public String getLastLog() {
        return lastLog;
    }

    public boolean allPlayersDone() {
        for (Player p : players) {
            if (!p.isStopped() && !p.isExploded() && !p.getPot().isExploded())
                return false;
        }
        return true;
    }
}