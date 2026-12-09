package back;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.function.BiConsumer;

import static back.FortuneRule.*;

public class QuacksGame {
    public enum Phase {
        FORTUNE, POTION, EVALUATION, END
    }

    @FunctionalInterface
    public interface FortuneChoice {
        int choose(Player player, String prompt, List<String> options);
    }

    private record BrewingStart(int rubies, int totalScore, boolean flaskFull) {}

    private static final int[] FOUR_PLAYER_CLOCKWISE_ORDER = {0, 1, 3, 2};

    private final ArrayList<Player> players = new ArrayList<>();
    private final int set;
    private final FortuneDeck deck = new FortuneDeck();
    private final IngredientsAndRubies supply;
    private final Random random = new Random();
    private final boolean[] firstWhiteDrawn;
    private final boolean[] secondChanceOffered;
    private final BrewingStart[] brewingStarts;
    private final int[] placedThisRound;
    private int round = 1;
    private Phase phase = Phase.FORTUNE;
    private FortuneCard currentFortune;
    private boolean scoresCounted;
    private String lastLog = "";

    public QuacksGame(int numPlayers, int set) {
        this.set = set;
        supply = new IngredientsAndRubies(set);
        firstWhiteDrawn = new boolean[numPlayers];
        secondChanceOffered = new boolean[numPlayers];
        brewingStarts = new BrewingStart[numPlayers];
        placedThisRound = new int[numPlayers];
        for (int i = 1; i <= numPlayers; i++) {
            players.add(new Player("Player" + i, set));
        }
    }

    public void startNewRound() {
        if (round >= 9) {
            phase = Phase.END;
            return;
        }
        round++;
        for (Player player : players) player.roundReset();
        phase = Phase.FORTUNE;
        currentFortune = null;
        scoresCounted = false;
        lastLog = "";
    }

    public void drawFortune() {
        if (phase == Phase.FORTUNE && currentFortune == null && !deck.isEmpty()) {
            currentFortune = deck.nextCard();
        }
    }

    public void startBrewing(FortuneChoice choice, BiConsumer<Integer, Integer> showDieRoll) {
        if (phase != Phase.FORTUNE || currentFortune == null) return;

        Player leader = Collections.max(players, Comparator.comparingInt(Player::getTotalScore));
        QuacksUtility utility = new QuacksUtility();
        for (Player player : players) {
            int tails = round == 1 ? 0 : utility.calculateRatTails(player, leader);
            player.setRatTails(hasFortune(RAT_INFESTATION) ? tails * 2 : tails);
        }
        if (currentFortune.isImmediate()) {
            applyImmediateFortune(choice, showDieRoll);
        }
        for (int i = 0; i < players.size(); i++) {
            Player player = players.get(i);
            player.getBag().shuffle();
            player.getPot().startBrewing(player.getRatTails());
            player.setRatStonePos(player.getPot().getStartSpace());
            firstWhiteDrawn[i] = false;
            secondChanceOffered[i] = false;
            placedThisRound[i] = 0;
            if (hasFortune(A_SECOND_CHANCE)) {
                brewingStarts[i] = new BrewingStart(player.getRubies(), player.getTotalScore(), player.isFlaskFull());
            }
        }
        phase = Phase.POTION;
    }

    private void applyImmediateFortune(FortuneChoice choice, BiConsumer<Integer, Integer> showDieRoll) {
        int fewestPoints = players.stream().mapToInt(Player::getTotalScore).min().orElseThrow();
        int fewestRubies = players.stream().mapToInt(Player::getRubies).min().orElseThrow();
        int[] drawSums = hasFortune(LESS_IS_MORE) ? drawFortuneSums() : null;
        int lowestSum = drawSums == null ? 0 : Arrays.stream(drawSums).min().orElseThrow();
        for (int turn = 0; turn < players.size(); turn++) {
            int index = playerInTurnOrder(turn);
            Player player = players.get(index);
            switch (currentFortune.getRule()) {
                case A_GOOD_START -> tradeRatTails(player, choice);
                case AN_OPPORTUNISTIC_MOMENT -> upgradeDrawnChip(player, choice);
                case RAT_INFESTATION -> { } // Already applied to the rat-tail count.
                case CHOOSE_WISELY -> {
                    if (canTake(ChipColor.PURPLE, 1) && choose(choice, player, "Choose a reward.",
                            List.of("Move droplet 2 spaces", "Take a purple chip")) == 1) {
                        giveChip(player, ChipColor.PURPLE, 1);
                    } else {
                        player.moveDroplet(2);
                    }
                }
                case YOU_ONLY_GET_TO_CHOOSE_ONE -> chooseSupplyReward(player, choice, 2, "Take 3 rubies", 3, true);
                case ROLL_THE_DIE -> showDieRoll.accept(index, rollBonusDie(player));
                case BEGINNERS_BONUS -> {
                    if (player.getTotalScore() == fewestPoints) giveChip(player, ChipColor.GREEN, 1);
                }
                case RATS_ARE_YOUR_FRIENDS -> chooseSupplyReward(player, choice, 4,
                        "Take " + player.getRatTails() + " VP", player.getRatTails(), false);
                case WHEEL_AND_DEAL -> buyFortuneChip(player, choice);
                case LESS_IS_MORE -> {
                    if (drawSums[index] == lowestSum) giveChip(player, ChipColor.BLUE, 2);
                    else player.addRubies(1);
                }
                case JUST_IN_TIME -> {
                    Chip whiteOne = player.getBag().getAvailableChips().stream()
                            .filter(chip -> chip.getColor() == ChipColor.WHITE && chip.getValue() == 1)
                            .findFirst().orElse(null);
                    if (whiteOne != null && choose(choice, player, "Choose a reward.",
                            List.of("Gain 4 VP", "Remove a white 1-chip")) == 1) {
                        player.getBag().getAvailableChips().remove(whiteOne);
                        supply.returnIngredient(whiteOne);
                    } else {
                        player.addCurrentScore(4);
                    }
                }
                case THE_POT_IS_FILLING_UP -> player.moveDroplet(1);
                case CHARITY -> {
                    if (player.getRubies() == fewestRubies) player.addRubies(1);
                }
                default -> throw new IllegalStateException("Unexpected immediate fortune: " + currentFortune.getRule());
            }
        }
    }

    public int playerInTurnOrder(int turn) {
        // Player slots run top-left, top-right, bottom-left, bottom-right.
        int index = (round - 1 + turn) % players.size();
        return players.size() == 4 ? FOUR_PLAYER_CLOCKWISE_ORDER[index] : index;
    }

    public int getFinalRoundBrewerIndex() {
        if (round != 9 || phase != Phase.POTION) return -1;
        // anyone done with their pot gets skipped here
        for (int turn = 0; turn < players.size(); turn++) {
            int index = playerInTurnOrder(turn);
            if (!isFinishedBrewing(players.get(index))) return index;
        }
        return -1;
    }

    private int choose(FortuneChoice choice, Player player, String prompt, List<String> options) {
        if (options.size() == 1) return 0;
        int selected = choice.choose(player, prompt, List.copyOf(options));
        return selected >= 0 && selected < options.size() ? selected : 0;
    }

    private void tradeRatTails(Player player, FortuneChoice choice) {
        List<String> options = new ArrayList<>();
        options.add("Keep all rat tails");
        for (int tails = 1; tails <= Math.min(3, player.getRatTails()); tails++) {
            options.add("Trade " + tails + " for " + tails + (tails == 1 ? " ruby" : " rubies"));
        }
        int traded = choose(choice, player, "You have " + player.getRatTails() + " rat tails.", options);
        player.setRatTails(player.getRatTails() - traded);
        player.addRubies(traded);
    }

    private void upgradeDrawnChip(Player player, FortuneChoice choice) {
        Bag bag = player.getBag();
        List<Chip> drawn = drawChips(bag, 4);
        List<Chip> eligible = new ArrayList<>();
        if (player.getRubies() > 0) {
            for (Chip chip : drawn) {
                if (canTake(chip.getColor(), nextChipValue(chip))) eligible.add(chip);
            }
        }
        Chip exchanged = null;
        if (eligible.isEmpty()) {
            giveChip(player, ChipColor.GREEN, 1);
        } else {
            List<String> options = new ArrayList<>();
            // keeping them just means they go back in the bag
            options.add("Keep all drawn chips");
            for (Chip chip : eligible) {
                options.add("Trade " + chip + " for " + chip.getColor() + " " + nextChipValue(chip));
            }
            int selected = choose(choice, player, "Drawn chips: " + drawn, options);
            if (selected > 0) {
                exchanged = eligible.get(selected - 1);
                giveChip(player, exchanged.getColor(), nextChipValue(exchanged));
                bag.getDrawnChips().remove(exchanged);
                supply.returnIngredient(exchanged);
            }
        }
        for (Chip chip : drawn) {
            if (chip != exchanged) bag.returnChip(chip);
        }
    }

    private int nextChipValue(Chip chip) {
        if (chip.getValue() == 1) return 2;
        if (chip.getValue() == 2) return chip.getColor() == ChipColor.WHITE ? 3 : 4;
        return 0;
    }

    private List<Chip> drawChips(Bag bag, int count) {
        List<Chip> chips = new ArrayList<>();
        for (int i = 0; i < count && !bag.getAvailableChips().isEmpty(); i++) chips.add(bag.draw());
        return chips;
    }

    private int[] drawFortuneSums() {
        int[] sums = new int[players.size()];
        for (int i = 0; i < players.size(); i++) {
            Bag bag = players.get(i).getBag();
            List<Chip> drawn = drawChips(bag, 5);
            sums[i] = drawn.stream().mapToInt(Chip::getValue).sum();
            drawn.forEach(bag::returnChip);
        }
        return sums;
    }

    private boolean canTake(ChipColor color, int value) {
        return isIngredientUnlocked(color) && supply.getRemaining(color, value) > 0;
    }

    public boolean isIngredientUnlocked(ChipColor color) {
        return (color != ChipColor.YELLOW || round >= 2)
                && (color != ChipColor.PURPLE || round >= 3);
    }

    private void giveChip(Player player, ChipColor color, int value) {
        Chip chip = supply.takeIngredient(color, value);
        if (chip != null) player.addChipToBag(chip);
    }

    private List<Chip> availableChips(int value) {
        List<Chip> chips = new ArrayList<>();
        for (ChipColor color : ChipColor.values()) {
            if (canTake(color, value)) chips.add(new Chip(color, value));
        }
        return chips;
    }

    private void chooseSupplyReward(Player player, FortuneChoice choice, int value,
                                    String alternative, int amount, boolean allowBlack) {
        List<Chip> chips = availableChips(value);
        if (allowBlack && canTake(ChipColor.BLACK, 1)) chips.add(new Chip(ChipColor.BLACK, 1));
        List<String> options = new ArrayList<>();
        options.add(alternative);
        for (Chip chip : chips) options.add("Take " + chip);
        int selected = choose(choice, player, "Choose a reward.", options);
        if (selected == 0) {
            if (allowBlack) player.addRubies(amount);
            else player.addCurrentScore(amount);
        } else {
            Chip reward = chips.get(selected - 1);
            giveChip(player, reward.getColor(), reward.getValue());
        }
    }

    private void buyFortuneChip(Player player, FortuneChoice choice) {
        if (player.getRubies() == 0) return;
        List<Chip> chips = availableChips(1);
        chips.removeIf(chip -> chip.getColor() == ChipColor.PURPLE || chip.getColor() == ChipColor.BLACK);
        List<String> options = new ArrayList<>();
        options.add("Keep your ruby");
        for (Chip chip : chips) options.add("Take " + chip);
        int selected = choose(choice, player, "Trade 1 ruby for a chip?", options);
        if (selected > 0 && player.spendRubies(1)) {
            giveChip(player, chips.get(selected - 1).getColor(), 1);
        }
    }

    public boolean returnFirstWhiteChip(int index, Chip chip, FortuneChoice choice) {
        if (!hasFortune(WELL_STIRRED) || chip.getColor() != ChipColor.WHITE || firstWhiteDrawn[index]) {
            return false;
        }
        firstWhiteDrawn[index] = true;
        Player player = players.get(index);
        if (choose(choice, player, "You drew your first white chip (" + chip + ").",
                List.of("Keep chip", "Return chip")) == 0) return false;
        player.getBag().returnChip(chip);
        return true;
    }

    public int explosionThreshold(Player player) {
        int normal = player.getPot().getExplosionThreshold(set);
        return hasFortune(LIVING_IN_LUXURY) ? Math.max(9, normal) : normal;
    }

    public void handleDraw(int index, Chip chip, FortuneChoice choice) {
        Player player = players.get(index);
        int orangeBonus = hasFortune(PUMPKIN_PATCH_PARTY) && chip.getColor() == ChipColor.ORANGE ? 1 : 0;
        int minimumLimit = hasFortune(LIVING_IN_LUXURY) ? 9 : 7;
        lastLog = player.getPot().placeChip(chip, player, set, orangeBonus, minimumLimit);
        placedThisRound[index]++;
        if (hasFortune(A_SECOND_CHANCE) && !secondChanceOffered[index] && placedThisRound[index] == 5) {
            secondChanceOffered[index] = true;
            if (choose(choice, player, "You placed your fifth chip. Restart your potion?",
                    List.of("Continue", "Restart potion")) == 1) {
                BrewingStart start = brewingStarts[index];
                player.restartBrewing(start.rubies(), start.totalScore(), start.flaskFull());
                lastLog = player.getName() + " restarted their potion.";
            }
        }
        if (player.getPot().isExploded()) player.explode();
    }

    public void applyBeforeScoring(FortuneChoice choice) {
        if (hasFortune(STRONG_INGREDIENT)) {
            for (int turn = 0; turn < players.size(); turn++) {
                int index = playerInTurnOrder(turn);
                Player player = players.get(index);
                if (!player.isExploded() && !player.getPot().isExploded()) placeExtraIngredient(index, choice);
            }
        }
        if (hasFortune(SCHADENFREUDE)) {
            for (int turn = 0; turn < players.size(); turn++) {
                int index = playerInTurnOrder(turn);
                Player player = players.get(index);
                if (!player.isExploded() && !player.getPot().isExploded()) continue;
                Player neighbor = players.get(playerInTurnOrder(turn + 1));
                List<Chip> chips = availableChips(2);
                if (chips.isEmpty()) continue;
                List<String> options = chips.stream().map(Chip::toString).toList();
                Chip reward = chips.get(choose(choice, neighbor, player.getName() + "'s pot exploded. Take a 2-chip.", options));
                giveChip(neighbor, reward.getColor(), 2);
            }
        }
        if (hasFortune(SEASONED_PERFECTLY)) {
            for (Player player : players) {
                if (player.getPot().getWhiteSum() == 7) player.moveDroplet(1);
            }
        }
    }

    private void placeExtraIngredient(int index, FortuneChoice choice) {
        Player player = players.get(index);
        List<String> counts = new ArrayList<>();
        counts.add("Skip");
        for (int i = 1; i <= Math.min(5, player.getBagSize()); i++) counts.add("Draw " + i);
        int count = choose(choice, player, "How many chips would you like to draw?", counts);
        if (count == 0) return;
        Bag bag = player.getBag();
        List<Chip> chips = drawChips(bag, count);
        List<String> options = new ArrayList<>();
        options.add("Return all drawn chips");
        for (Chip chip : chips) options.add("Place " + chip);
        int selected = choose(choice, player, "You may place one drawn chip.", options);
        Chip placed = selected == 0 ? null : chips.get(selected - 1);
        for (Chip chip : chips) {
            if (chip != placed) bag.returnChip(chip);
        }
        if (placed != null) handleDraw(index, placed, choice);
    }

    public void applyPurpleExchanges(FortuneChoice choice) {
        if (set != 4) return;
        for (int turn = 0; turn < players.size(); turn++) {
            Player player = players.get(playerInTurnOrder(turn));
            Potion pot = player.getPot();
            int purple = pot.countIngredient(ChipColor.PURPLE);
            if (purple == 0) continue;

            // two purple is the odd one, that trades a 2
            int oldValue = purple == 2 ? 2 : 1;
            int newValue = purple == 1 ? 2 : 4;
            List<Chip> eligible = new ArrayList<>();
            List<String> options = new ArrayList<>();
            options.add("Skip exchange");
            for (ChipColor color : ChipColor.values()) {
                if (!canTake(color, newValue)) continue;
                for (PlacedChip placed : pot.getPlacedChips()) {
                    Chip chip = placed.getChip();
                    if (chip.getColor() == color && chip.getValue() == oldValue) {
                        eligible.add(chip);
                        options.add("Trade " + chip + " for " + color + " " + newValue);
                        break;
                    }
                }
            }
            int selected = choose(choice, player, "Ghost's Breath: trade a chip from your pot?", options);
            if (selected == 0) continue;

            Chip traded = eligible.get(selected - 1);
            Chip upgrade = supply.takeIngredient(traded.getColor(), newValue);
            if (upgrade == null) continue;
            player.getBag().getDrawnChips().remove(traded);
            player.addChipToBag(upgrade);
            supply.returnIngredient(traded);
            // The trade changes next round's bag. This round's scoring space stays put.
            pot.getPlacedChips().removeIf(placed -> placed.getChip() == traded);
        }
    }

    public List<Player> getWinners() {
        List<Player> winners = new ArrayList<>();
        int bestScore = -1;
        int fullestPot = -1;
        for (Player player : players) {
            int score = player.getTotalScore() + player.getCurrentScore();
            // check the pot when the points match
            int pot = player.getCurrentPosition();
            if (score > bestScore || (score == bestScore && pot > fullestPot)) {
                winners.clear();
                bestScore = score;
                fullestPot = pot;
            }
            if (score == bestScore && pot == fullestPot) winners.add(player);
        }
        return winners;
    }

    public boolean hasFortune(FortuneRule rule) {
        return currentFortune != null && currentFortune.getRule() == rule;
    }

    public int rollBonusDie(Player player) {
        // the two one-point faces share the same artwork and reward
        int roll = Math.min(random.nextInt(6), 4);
        switch (roll) {
            case 0 -> player.addCurrentScore(2);
            case 1 -> player.moveDroplet(1);
            case 2 -> giveChip(player, ChipColor.ORANGE, 1);
            case 3 -> player.addRubies(1);
            case 4 -> player.addCurrentScore(1);
        }
        return roll;
    }

    public ArrayList<Player> getPlayers() { return players; }
    public IngredientsAndRubies getSupply() { return supply; }
    public Phase getPhase() { return phase; }
    public void setPhase(Phase phase) { this.phase = phase; }
    public int getRound() { return round; }
    public int getSet() { return set; }
    public FortuneCard getCurrentFortune() { return currentFortune; }
    public boolean isScoresCounted() { return scoresCounted; }
    public void setScoresCounted(boolean counted) { scoresCounted = counted; }
    public String getLastLog() { return lastLog; }

    public boolean allPlayersDone() {
        // still brewing if even one pot ain't done
        for (Player player : players) {
            if (!isFinishedBrewing(player)) return false;
        }
        return true;
    }

    public boolean isFinishedBrewing(Player player) {
        return player.isStopped() || player.isExploded() || player.getPot().isExploded();
    }
}
