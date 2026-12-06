package back;

import java.util.*;

public class QuacksGame {
    public enum Phase {
        FORTUNE, POTION, EVALUATION, END
    }

    public enum PromptType {
        NONE,
        FLASK,
        WELL_STIRRED,
        SECOND_CHANCE,
        SAVED_RED_CHIP,
        EXPLOSION_REWARD,
        REFILL_OR_TRADE,
        MODAL_CHOICE
    }

    public static class ChoiceOption {
        private final String label;
        private final Runnable action;

        public ChoiceOption(String label, Runnable action) {
            this.label = label;
            this.action = action;
        }

        public String getLabel() { return label; }
        public void execute() { action.run(); }
    }

    private final ArrayList<Player> players;
    private final int numPlayers;
    private int round;
    private int startPlayerIndex;
    private Phase phase;
    private final int set;
    private final FortuneDeck deck;
    private final IngredientsAndRubies supply;
    private FortuneCard currentFortune;
    private String lastLog = "";

    //player states
    private final int[] playerCoins;
    private final int[] dieRolls;
    private final boolean[] rubyEarned;
    private final boolean[] refillDone;

    // active prompt state
    private PromptType promptType = PromptType.NONE;
    private int promptPlayerIndex = -1;
    private Chip pendingChip;
    private boolean evaluationReadyForBuying = false;

    // fortune and ingredient logs
    private String modalTitle = "";
    private String modalSubtitle = "";
    private final ArrayList<ChoiceOption> modalOptions = new ArrayList<>();

    private final Random random = new Random();

    // rat tail thresholds for scoring
    private static final int[] RAT_TAIL_THRESHOLDS = {
            1, 4, 7, 10, 12, 14, 16, 18, 20, 22, 24, 26, 28, 30, 32, 34, 36, 38, 40, 42, 44, 46, 48,
            51, 53, 55, 57, 59, 61, 63, 65, 67, 69, 71, 73, 75, 77, 79, 81, 83, 85, 87, 89, 91, 93, 95, 97, 99
    };

    public QuacksGame(int numPlayers, int s) {
        this.numPlayers = numPlayers;
        this.set = s;
        this.round = 1;
        this.startPlayerIndex = 0;
        this.phase = Phase.FORTUNE;
        this.deck = new FortuneDeck();
        this.supply = new IngredientsAndRubies(s);
        this.players = new ArrayList<>();
        for (int i = 1; i <= numPlayers; i++) {
            players.add(new Player("Player " + i, s));
        }

        this.playerCoins = new int[numPlayers];
        this.dieRolls = new int[numPlayers];
        this.rubyEarned = new boolean[numPlayers];
        this.refillDone = new boolean[numPlayers];
        Arrays.fill(dieRolls, -1);
        this.lastLog = "Click the Fortune deck to begin Round 1!";
    }

    // ---------------------------------------------------------------- Rat Tails & Rounds
    public static int countRatTailsBetween(int leaderScore, int trailingScore) {
        if (trailingScore >= leaderScore) return 0;
        int tails = 0;
        for (int threshold : RAT_TAIL_THRESHOLDS) {
            if (threshold >= trailingScore && threshold < leaderScore) {
                tails++;
            }
        }
        return tails;
    }

    public void computeRatTailsForRound() {
        if (round < 2) {
            for (Player p : players) p.setRatTails(0);
            return;
        }
        int maxScore = 0;
        for (Player p : players) {
            maxScore = Math.max(maxScore, p.getTotalScore());
        }
        int mult = (currentFortune != null && currentFortune.getRule() == FortuneRule.RAT_INFESTATION) ? 2 : 1;
        for (Player p : players) {
            p.setRatTails(countRatTailsBetween(maxScore, p.getTotalScore()) * mult);
        }
    }

    public void startNewRound() {
        // Round 9 is the final round. Commit its score without resetting the
        // cauldrons/bags: the final board positions are needed for tie-breaking
        // and should remain visible on the scoreboard/game-over screen.
        if (round >= 9) {
            for (Player p : players) {
                p.finishGameRound();
            }
            phase = Phase.END;
            promptType = PromptType.NONE;
            promptPlayerIndex = -1;
            evaluationReadyForBuying = false;
            clearModal();
            lastLog = "GAME OVER! Winner(s): " + getWinners().stream()
                    .map(Player::getName).collect(java.util.stream.Collectors.joining(", "));
            return;
        }

        for (Player p : players) {
            p.roundReset();
        }

        round++;
        startPlayerIndex = (startPlayerIndex + 1) % numPlayers;
        phase = Phase.FORTUNE;
        currentFortune = null;
        promptType = PromptType.NONE;
        promptPlayerIndex = -1;
        pendingChip = null;
        evaluationReadyForBuying = false;
        clearModal();

        Arrays.fill(dieRolls, -1);
        Arrays.fill(refillDone, false);
        Arrays.fill(rubyEarned, false);
        Arrays.fill(playerCoins, 0);

        if (round == 6) {
            for (Player p : players) {
                Chip w1 = supply.takeIngredient(ChipColor.WHITE, 1);
                if (w1 == null) w1 = new Chip(ChipColor.WHITE, 1);
                p.addChipToBag(w1);
                p.getBag().shuffle();
            }
            lastLog = "Round 6: Every player adds 1 White 1-chip to their bag! Click Fortune deck.";
        } else {
            lastLog = "Round " + round + "! Click the Fortune deck.";
        }
    }

    // ---------------------------------------------------------------- Fortune Phase
    public void revealFortuneCard() {
        if (phase != Phase.FORTUNE || currentFortune != null || deck.isEmpty()) return;
        currentFortune = deck.nextCard();
        computeRatTailsForRound();
        phase = Phase.POTION;
        lastLog = "Fortune: " + currentFortune.getRule().name().replace('_', ' ');

        if (currentFortune.getType() != FortuneType.PURPLE) return;

        switch (currentFortune.getRule()) {
            case RAT_INFESTATION -> {
                computeRatTailsForRound();
                lastLog = "Rat Infestation: Rat tails are doubled this round!";
            }
            case BEGINNERS_BONUS -> {
                int minVP = Integer.MAX_VALUE;
                for (Player p : players) minVP = Math.min(minVP, p.getTotalScore());
                for (Player p : players) {
                    if (p.getTotalScore() == minVP) {
                        Chip g1 = supply.takeIngredient(ChipColor.GREEN, 1);
                        if (g1 != null) p.addChipToBag(g1);
                    }
                }
                lastLog = "Beginner's Bonus: Lowest VP player(s) receive 1 Green 1-chip.";
            }
            case THE_POT_IS_FILLING_UP -> {
                for (Player p : players) moveDropletForward(p, 1);
                lastLog = "The Pot is Filling Up: Everyone moves their droplet 1 space forward!";
            }
            case CHARITY -> {
                int minRubies = Integer.MAX_VALUE;
                for (Player p : players) minRubies = Math.min(minRubies, p.getRubies());
                for (Player p : players) {
                    if (p.getRubies() == minRubies && supply.takeRuby()) {
                        p.addRubies(1);
                    }
                }
                lastLog = "Charity: Player(s) with fewest rubies receive 1 ruby.";
            }
            case ROLL_THE_DIE -> {
                for (int i = 0; i < numPlayers; i++) rollBonusDie(players.get(i), i);
                lastLog = "Roll the Die: Everyone rolled the Bonus Die!";
            }
            case LESS_IS_MORE -> resolveLessIsMore();
            case A_GOOD_START, AN_OPPORTUNISTIC_MOMENT, CHOOSE_WISELY,
                 YOU_ONLY_GET_TO_CHOOSE_ONE, RATS_ARE_YOUR_FRIENDS,
                 WHEEL_AND_DEAL, JUST_IN_TIME -> startPurpleFortuneSequence(0);
            default -> { }
        }
    }

    private void resolveLessIsMore() {
        int[] sums = new int[numPlayers];
        int minSum = Integer.MAX_VALUE;
        StringBuilder summary = new StringBuilder("Less is More: ");
        for (int i = 0; i < numPlayers; i++) {
            Player p = players.get(i);
            ArrayList<Chip> drawn = new ArrayList<>();
            int s = 0;
            for (int k = 0; k < 5; k++) {
                Chip c = p.getBag().draw();
                if (c != null) {
                    drawn.add(c);
                    s += c.getValue();
                }
            }
            sums[i] = s;
            minSum = Math.min(minSum, s);
            for (Chip c : drawn) p.getBag().returnChip(c);
            summary.append(p.getName()).append("=").append(s).append(" ");
        }
        for (int i = 0; i < numPlayers; i++) {
            Player p = players.get(i);
            if (sums[i] == minSum) {
                Chip b2 = supply.takeIngredient(ChipColor.BLUE, 2);
                if (b2 != null) p.addChipToBag(b2);
            } else {
                p.addRubies(1);
            }
        }
        lastLog = summary + "(Lowest gets Blue 2, others +1 Ruby)";
    }

    private void startPurpleFortuneSequence(int idx) {
        if (idx >= numPlayers) {
            clearModal();
            return;
        }
        Player p = players.get(idx);
        ArrayList<ChoiceOption> opts = new ArrayList<>();
        FortuneRule rule = currentFortune.getRule();

        switch (rule) {
            case A_GOOD_START -> {
                opts.add(new ChoiceOption("Use Rat Stone normally (" + p.getRatTails() + " rat tails)", () -> { }));
                for (int r = 1; r <= Math.min(3, p.getRatTails()); r++) {
                    final int spend = r;
                    opts.add(new ChoiceOption("Pass up " + spend + " rat tail(s) -> +" + spend + " Ruby", () -> {
                        p.setRatTails(p.getRatTails() - spend);
                        p.addRubies(spend);
                    }));
                }
                openModal("A GOOD START — " + p.getName(), "Keep rat tails or trade 1–3 for rubies:", opts, () -> startPurpleFortuneSequence(idx + 1));
            }
            case AN_OPPORTUNISTIC_MOMENT -> {
                ArrayList<Chip> peeked = new ArrayList<>();
                for (int k = 0; k < 4; k++) {
                    Chip c = p.getBag().draw();
                    if (c != null) peeked.add(c);
                }
                for (Chip c : peeked) {
                    int nextVal = c.getValue() == 1 ? 2 : (c.getValue() == 2 ? 4 : -1);
                    boolean validColor = c.getColor() != ChipColor.WHITE && c.getColor() != ChipColor.ORANGE
                            && c.getColor() != ChipColor.BLACK && c.getColor() != ChipColor.PURPLE;
                    if (validColor && nextVal > 0 && supply.getRemaining(c.getColor(), nextVal) > 0) {
                        opts.add(new ChoiceOption("Upgrade " + c + " -> " + c.getColor() + " " + nextVal, () -> {
                            for (Chip other : peeked) p.getBag().returnChip(other);
                            p.getBag().getAvailableChips().remove(c);
                            Chip up = supply.takeIngredient(c.getColor(), nextVal);
                            if (up != null) p.addChipToBag(up);
                            p.getBag().shuffle();
                        }));
                    }
                }
                opts.add(new ChoiceOption("Take 1 Green 1-chip instead", () -> {
                    for (Chip other : peeked) p.getBag().returnChip(other);
                    Chip g1 = supply.takeIngredient(ChipColor.GREEN, 1);
                    if (g1 != null) p.addChipToBag(g1);
                }));
                openModal("AN OPPORTUNISTIC MOMENT — " + p.getName(), "Drawn 4: " + peeked, opts, () -> startPurpleFortuneSequence(idx + 1));
            }
            case CHOOSE_WISELY -> {
                opts.add(new ChoiceOption("Move droplet 2 spaces forward", () -> moveDropletForward(p, 2)));
                opts.add(new ChoiceOption("Take 1 Purple 1-chip", () -> {
                    if (round >= 3) {
                        Chip purp = supply.takeIngredient(ChipColor.PURPLE, 1);
                        if (purp != null) p.addChipToBag(purp);
                    } else {
                        lastLog = "Purple book not unlocked yet! Moved droplet 2 spaces instead.";
                        moveDropletForward(p, 2);
                    }
                }));
                openModal("CHOOSE WISELY — " + p.getName(), "Choose your bonus:", opts, () -> startPurpleFortuneSequence(idx + 1));
            }
            case YOU_ONLY_GET_TO_CHOOSE_ONE -> {
                opts.add(new ChoiceOption("Take 1 Black 1-chip", () -> {
                    Chip b1 = supply.takeIngredient(ChipColor.BLACK, 1);
                    if (b1 != null) p.addChipToBag(b1);
                }));
                for (ChipColor col : new ChipColor[]{ChipColor.GREEN, ChipColor.BLUE, ChipColor.RED, ChipColor.YELLOW}) {
                    if (col == ChipColor.YELLOW && round < 2) continue;
                    if (supply.getRemaining(col, 2) > 0) {
                        opts.add(new ChoiceOption("Take 1 " + col.name() + " 2-chip", () -> {
                            Chip c2 = supply.takeIngredient(col, 2);
                            if (c2 != null) p.addChipToBag(c2);
                        }));
                    }
                }
                opts.add(new ChoiceOption("Take 3 Rubies", () -> p.addRubies(3)));
                openModal("YOU ONLY GET TO CHOOSE ONE — " + p.getName(), "Pick one reward:", opts, () -> startPurpleFortuneSequence(idx + 1));
            }
            case RATS_ARE_YOUR_FRIENDS -> {
                for (ChipColor col : new ChipColor[]{ChipColor.GREEN, ChipColor.BLUE, ChipColor.RED, ChipColor.YELLOW}) {
                    if (col == ChipColor.YELLOW && round < 2) continue;
                    if (supply.getRemaining(col, 4) > 0) {
                        opts.add(new ChoiceOption("Take 1 " + col.name() + " 4-chip", () -> {
                            Chip c4 = supply.takeIngredient(col, 4);
                            if (c4 != null) p.addChipToBag(c4);
                        }));
                    }
                }
                opts.add(new ChoiceOption("Take " + p.getRatTails() + " VP (1 VP per rat tail)", () -> p.addTotalScore(p.getRatTails())));
                openModal("RATS ARE YOUR FRIENDS — " + p.getName(), "Choose a 4-chip or 1 VP per rat tail:", opts, () -> startPurpleFortuneSequence(idx + 1));
            }
            case WHEEL_AND_DEAL -> {
                if (p.getRubies() >= 1) {
                    for (ChipColor col : new ChipColor[]{ChipColor.ORANGE, ChipColor.GREEN, ChipColor.BLUE, ChipColor.RED, ChipColor.YELLOW}) {
                        if (col == ChipColor.YELLOW && round < 2) continue;
                        if (supply.getRemaining(col, 1) > 0) {
                            opts.add(new ChoiceOption("Pay 1 Ruby -> 1 " + col.name() + " 1-chip", () -> {
                                if (p.spendRubies(1)) {
                                    Chip c1 = supply.takeIngredient(col, 1);
                                    if (c1 != null) p.addChipToBag(c1);
                                }
                            }));
                        }
                    }
                }
                opts.add(new ChoiceOption("Pass (Do not trade)", () -> { }));
                openModal("WHEEL AND DEAL — " + p.getName(), "Rubies: " + p.getRubies(), opts, () -> startPurpleFortuneSequence(idx + 1));
            }
            case JUST_IN_TIME -> {
                opts.add(new ChoiceOption("Take 4 Victory Points", () -> p.addTotalScore(4)));
                boolean hasWhite1 = p.getBag().getAvailableChips().stream()
                        .anyMatch(c -> c.getColor() == ChipColor.WHITE && c.getValue() == 1);
                if (hasWhite1) {
                    opts.add(new ChoiceOption("Remove 1 White 1-chip from bag", () -> {
                        for (int k = 0; k < p.getBag().getAvailableChips().size(); k++) {
                            Chip c = p.getBag().getAvailableChips().get(k);
                            if (c.getColor() == ChipColor.WHITE && c.getValue() == 1) {
                                p.getBag().getAvailableChips().remove(k);
                                break;
                            }
                        }
                    }));
                }
                openModal("JUST IN TIME — " + p.getName(), "Choose one:", opts, () -> startPurpleFortuneSequence(idx + 1));
            }
            default -> startPurpleFortuneSequence(idx + 1);
        }
    }

    // ---------------------------------------------------------------- Brewing Phase
    public boolean canPlayerDraw(int index) {
        if (phase != Phase.POTION || promptType != PromptType.NONE) return false;
        Player p = players.get(index);
        return !p.isStopped() && !p.isExploded() && !p.getPot().isExploded() && p.getBagSize() > 0;
    }

    public boolean canPlayerStop(int index) {
        if (phase != Phase.POTION || promptType != PromptType.NONE) return false;
        Player p = players.get(index);
        return !p.isStopped() && !p.isExploded() && !p.getPot().isExploded();
    }

    public void requestDrawChip(int index) {
        if (!canPlayerDraw(index)) return;
        Player p = players.get(index);
        Chip c = p.getBag().draw();
        if (c == null) return;

        int limit = p.getPot().getExplosionThreshold(set, currentFortune);
        boolean wouldExplode = (c.getColor() == ChipColor.WHITE && p.getPot().getWhiteSum() + c.getValue() > limit);

        if (c.getColor() == ChipColor.WHITE && !p.hasUsedWellStirred()
                && currentFortune != null && currentFortune.getRule() == FortuneRule.WELL_STIRRED) {
            pendingChip = c;
            promptPlayerIndex = index;
            promptType = PromptType.WELL_STIRRED;
            lastLog = p.getName() + ": Well Stirred! Return White " + c.getValue() + " to bag?";
            return;
        }

        if (c.getColor() == ChipColor.WHITE && p.isFlaskFull() && !wouldExplode) {
            pendingChip = c;
            promptPlayerIndex = index;
            promptType = PromptType.FLASK;
            lastLog = p.getName() + ": Drew White " + c.getValue() + ". Use Flask to return it?";
            return;
        }

        completeChipPlacement(index, c);
    }

    public void respondToDrawPrompt(int index, boolean yes) {
        if (promptPlayerIndex != index) return;
        Player p = players.get(index);

        if (promptType == PromptType.WELL_STIRRED) {
            p.setUsedWellStirred(true);
            Chip c = pendingChip;
            pendingChip = null;
            promptType = PromptType.NONE;
            promptPlayerIndex = -1;
            if (yes) {
                p.getBag().returnChip(c);
                lastLog = p.getName() + " returned White " + c.getValue() + " via Well Stirred.";
            } else {
                completeChipPlacement(index, c);
            }
        } else if (promptType == PromptType.FLASK) {
            Chip c = pendingChip;
            pendingChip = null;
            promptType = PromptType.NONE;
            promptPlayerIndex = -1;
            if (yes) {
                p.useFlask();
                p.getBag().returnChip(c);
                lastLog = p.getName() + " used their Flask to return White " + c.getValue() + ".";
            } else {
                completeChipPlacement(index, c);
            }
        } else if (promptType == PromptType.SECOND_CHANCE) {
            promptType = PromptType.NONE;
            promptPlayerIndex = -1;
            if (yes) {
                p.restartRoundForSecondChance();
                lastLog = p.getName() + " used A Second Chance and restarted their pot!";
            }
            checkRoundBrewingComplete();
        }
    }

    private void completeChipPlacement(int index, Chip c) {
        Player p = players.get(index);
        lastLog = p.placeInPot(c, currentFortune);
        if (p.getPot().isExploded()) {
            p.explode();
        }

        // Blue Set 1: Crow Skull lookahead
        if (set == 1 && c.getColor() == ChipColor.BLUE && !p.isStopped() && !p.isExploded()) {
            int drawCount = c.getValue();
            ArrayList<Chip> peeked = new ArrayList<>();
            for (int k = 0; k < drawCount; k++) {
                Chip extra = p.getBag().draw();
                if (extra != null) peeked.add(extra);
            }
            if (!peeked.isEmpty()) {
                ArrayList<ChoiceOption> opts = new ArrayList<>();
                for (Chip opt : peeked) {
                    opts.add(new ChoiceOption("Place " + opt.getColor() + " " + opt.getValue(), () -> {
                        for (Chip other : peeked) {
                            if (other != opt) p.getBag().returnChip(other);
                        }
                        clearModal();
                        completeChipPlacement(index, opt);
                    }));
                }
                opts.add(new ChoiceOption("Return all to bag", () -> {
                    for (Chip other : peeked) p.getBag().returnChip(other);
                    clearModal();
                    checkSecondChanceOrDone(index);
                }));
                openModal("CROW SKULL (SET 1) — " + p.getName(), "Choose 1 chip to place or return all:", opts, null);
                return;
            }
        }

        checkSecondChanceOrDone(index);
    }

    private void checkSecondChanceOrDone(int index) {
        Player p = players.get(index);
        if (currentFortune != null && currentFortune.getRule() == FortuneRule.A_SECOND_CHANCE
                && !p.hasUsedSecondChance() && p.getPot().getPlacedChips().size() == 5) {
            promptPlayerIndex = index;
            promptType = PromptType.SECOND_CHANCE;
            lastLog = p.getName() + ": A Second Chance! Restart pot from scratch or continue?";
            return;
        }
        checkRoundBrewingComplete();
    }

    public void requestStopPlayer(int index) {
        if (!canPlayerStop(index)) return;
        Player p = players.get(index);
        p.stopDrawing();

        if (!p.isExploded() && !p.getPot().isExploded() && currentFortune != null
                && currentFortune.getRule() == FortuneRule.STRONG_INGREDIENT) {
            ArrayList<Chip> peeked = new ArrayList<>();
            for (int k = 0; k < 5; k++) {
                Chip extra = p.getBag().draw();
                if (extra != null) peeked.add(extra);
            }
            if (!peeked.isEmpty()) {
                ArrayList<ChoiceOption> opts = new ArrayList<>();
                for (Chip opt : peeked) {
                    opts.add(new ChoiceOption("Place " + opt.getColor() + " " + opt.getValue(), () -> {
                        for (Chip other : peeked) {
                            if (other != opt) p.getBag().returnChip(other);
                        }
                        clearModal();
                        lastLog = p.placeInPot(opt, currentFortune);
                        if (p.getPot().isExploded()) p.explode();
                        checkRoundBrewingComplete();
                    }));
                }
                opts.add(new ChoiceOption("Place none (return all)", () -> {
                    for (Chip other : peeked) p.getBag().returnChip(other);
                    clearModal();
                    checkRoundBrewingComplete();
                }));
                openModal("STRONG INGREDIENT — " + p.getName(), "Stopped safely! Draw up to 5 and optionally place 1:", opts, null);
                return;
            }
        }

        checkRoundBrewingComplete();
    }

    public boolean allPlayersDone() {
        for (Player p : players) {
            if (!p.isStopped() && !p.isExploded() && !p.getPot().isExploded()) {
                return false;
            }
        }
        return true;
    }

    private void checkRoundBrewingComplete() {
        if (!allPlayersDone() || phase == Phase.EVALUATION) return;
        if (set == 2) {
            for (int i = 0; i < numPlayers; i++) {
                if (!players.get(i).getPot().getSavedRedChips().isEmpty()) {
                    promptPlayerIndex = i;
                    promptType = PromptType.SAVED_RED_CHIP;
                    lastLog = players.get(i).getName() + ": Place saved Red chip or save for later?";
                    return;
                }
            }
        }
        beginEvaluation();
    }

    public void respondToSavedRedChip(int playerIdx, boolean placeNow) {
        if (promptType != PromptType.SAVED_RED_CHIP || promptPlayerIndex != playerIdx) return;
        Player p = players.get(playerIdx);
        if (placeNow) {
            p.getPot().placeSavedRedChip(0, p, set);
            if (!p.getPot().getSavedRedChips().isEmpty()) return;
        }
        for (int i = playerIdx + 1; i < numPlayers; i++) {
            if (!players.get(i).getPot().getSavedRedChips().isEmpty()) {
                promptPlayerIndex = i;
                return;
            }
        }
        promptType = PromptType.NONE;
        promptPlayerIndex = -1;
        beginEvaluation();
    }

    // ---------------------------------------------------------------- Evaluation Phases A–F
    public int getScoringSpace(Player p) { return p.getPot().getScoringSpace(); }
    public int getScoringCoins(Player p) { return Potion.getCoinsForSpace(getScoringSpace(p)); }
    public int getScoringVP(Player p) { return Potion.getVPsForSpace(getScoringSpace(p)); }
    public boolean hasScoringRuby(Player p) { return Potion.hasRubyForSpace(getScoringSpace(p)); }

    private void beginEvaluation() {
        phase = Phase.EVALUATION;
        evaluationReadyForBuying = false;
        promptType = PromptType.NONE;
        promptPlayerIndex = -1;
        Arrays.fill(dieRolls, -1);
        Arrays.fill(refillDone, false);

        for (int i = 0; i < numPlayers; i++) {
            Player p = players.get(i);
            playerCoins[i] = getScoringCoins(p);
            rubyEarned[i] = false;

            if (currentFortune != null && currentFortune.getRule() == FortuneRule.SEASONED_PERFECTLY
                    && p.getPot().getWhiteSum() == 7) {
                moveDropletForward(p, 1);
            }
            if ((p.isExploded() || p.getPot().isExploded()) && currentFortune != null
                    && currentFortune.getRule() == FortuneRule.SCHADENFREUDE) {
                Player leftPlayer = players.get((i + 1) % numPlayers);
                Chip bonus2 = supply.takeIngredient(ChipColor.BLUE, 2);
                if (bonus2 == null) bonus2 = supply.takeIngredient(ChipColor.GREEN, 2);
                if (bonus2 != null) leftPlayer.addChipToBag(bonus2);
            }
        }

        // Phase A: bonus die
        int bestVP = -1;
        int bestSpace = -1;
        for (Player p : players) {
            if (!p.isExploded() && !p.getPot().isExploded()) {
                int vp = getScoringVP(p);
                int sp = getScoringSpace(p);
                if (vp > bestVP || (vp == bestVP && sp > bestSpace)) {
                    bestVP = vp;
                    bestSpace = sp;
                }
            }
        }
        int rollsPerWinner = (currentFortune != null && currentFortune.getRule() == FortuneRule.THE_POT_IS_FULL) ? 2 : 1;
        for (int i = 0; i < numPlayers; i++) {
            Player p = players.get(i);
            if (!p.isExploded() && !p.getPot().isExploded() && bestVP >= 0
                    && getScoringVP(p) == bestVP && getScoringSpace(p) == bestSpace) {
                for (int r = 0; r < rollsPerWinner; r++) rollBonusDie(p, i);
            }
        }

        // Phase B: black, green, purple
        resolveBlackChips();
        resolveGreenAndPurpleChips(0);
    }

    private void resolveBlackChips() {
        for (int i = 0; i < numPlayers; i++) {
            Player p = players.get(i);
            int count = p.getPot().countIngredient(ChipColor.BLACK);
            if (numPlayers == 2) {
                int other = players.get(1 - i).getPot().countIngredient(ChipColor.BLACK);
                if (count == other) {
                    moveDropletForward(p, 1);
                } else if (count > other) {
                    moveDropletForward(p, 1);
                    p.addRubies(1);
                    rubyEarned[i] = true;
                }
                continue;
            }
            int neighbors = 0;
            int beaten = 0;
            for (int j = 0; j < numPlayers; j++) {
                boolean isNeighbor = (numPlayers <= 3) ? (i != j)
                        : ((i == 0 && (j == 1 || j == 2)) || (i == 1 && (j == 0 || j == 3))
                        || (i == 2 && (j == 0 || j == 3)) || (i == 3 && (j == 1 || j == 2)));
                if (isNeighbor) {
                    neighbors++;
                    if (count > players.get(j).getPot().countIngredient(ChipColor.BLACK)) beaten++;
                }
            }
            if (beaten > 0) moveDropletForward(p, 1);
            if (beaten == neighbors && neighbors > 0) {
                p.addRubies(1);
                rubyEarned[i] = true;
            }
        }
    }

    private void resolveGreenAndPurpleChips(int playerIdx) {
        if (playerIdx >= numPlayers) {
            finishPhaseCAndD();
            return;
        }
        Player p = players.get(playerIdx);
        ArrayList<PlacedChip> placed = p.getPot().getPlacedChips();

        if (set == 3 && p.getPot().getWhiteSum() == 7) {
            int greenSum = 0;
            for (PlacedChip pc : placed) {
                if (pc.getChip().getColor() == ChipColor.GREEN) greenSum += pc.getChip().getValue();
            }
            if (greenSum > 0) p.getPot().advanceLastChip(greenSum);
        }

        if (set == 1) {
            for (int j = Math.max(0, placed.size() - 2); j < placed.size(); j++) {
                if (placed.get(j).getChip().getColor() == ChipColor.GREEN) {
                    p.addRubies(1);
                    rubyEarned[playerIdx] = true;
                }
            }
        } else if (set == 2) {
            for (int j = Math.max(0, placed.size() - 2); j < placed.size(); j++) {
                Chip ch = placed.get(j).getChip();
                if (ch.getColor() == ChipColor.GREEN) {
                    if (ch.getValue() == 1) {
                        Chip o1 = supply.takeIngredient(ChipColor.ORANGE, 1);
                        if (o1 != null) p.addChipToBag(o1);
                    } else if (ch.getValue() == 2) {
                        Chip b1 = supply.takeIngredient(ChipColor.BLUE, 1);
                        if (b1 == null) b1 = supply.takeIngredient(ChipColor.RED, 1);
                        if (b1 != null) p.addChipToBag(b1);
                    } else if (ch.getValue() == 4) {
                        Chip y1 = supply.takeIngredient(ChipColor.YELLOW, 1);
                        if (y1 == null) y1 = supply.takeIngredient(ChipColor.PURPLE, 1);
                        if (y1 != null) p.addChipToBag(y1);
                    }
                }
            }
        } else if (set == 4) {
            int endGreens = 0;
            for (int j = Math.max(0, placed.size() - 2); j < placed.size(); j++) {
                if (placed.get(j).getChip().getColor() == ChipColor.GREEN) endGreens++;
            }
            if (endGreens > 0 && p.getRubies() >= 1) {
                ArrayList<ChoiceOption> opts = new ArrayList<>();
                int maxSpend = Math.min(endGreens, p.getRubies());
                for (int k = 1; k <= maxSpend; k++) {
                    final int spend = k;
                    opts.add(new ChoiceOption("Pay " + spend + " Ruby -> Move Droplet +" + spend, () -> {
                        if (p.spendRubies(spend)) moveDropletForward(p, spend);
                    }));
                }
                opts.add(new ChoiceOption("Keep Rubies", () -> { }));
                openModal("GARDEN SPIDER (SET 4) — " + p.getName(), "Pay 1 ruby per end Green chip to advance droplet:", opts, () -> resolvePurpleForPlayer(playerIdx));
                return;
            }
        }

        resolvePurpleForPlayer(playerIdx);
    }

    private void resolvePurpleForPlayer(int playerIdx) {
        Player p = players.get(playerIdx);
        ArrayList<PlacedChip> placed = p.getPot().getPlacedChips();
        int purpleCount = p.getPot().countIngredient(ChipColor.PURPLE);

        if (set == 1) {
            if (purpleCount == 1) p.addCurrentScore(1);
            else if (purpleCount == 2) {
                p.addCurrentScore(1);
                p.addRubies(1);
                rubyEarned[playerIdx] = true;
            } else if (purpleCount >= 3) {
                p.addCurrentScore(2);
                moveDropletForward(p, 1);
            }
            resolveGreenAndPurpleChips(playerIdx + 1);
        } else if (set == 3) {
            for (PlacedChip pc : placed) {
                if (pc.getChip().getColor() == ChipColor.PURPLE) {
                    int pos = pc.getPosition();
                    if (pos >= 30) p.addCurrentScore(3);
                    else if (pos >= 20) p.addCurrentScore(2);
                    else if (pos >= 10) p.addCurrentScore(1);
                }
            }
            resolveGreenAndPurpleChips(playerIdx + 1);
        } else if (set == 2 && purpleCount >= 1) {
            ArrayList<ChoiceOption> opts = new ArrayList<>();
            opts.add(new ChoiceOption("Discard 1 Purple -> Black 1 + 1 VP + 1 Ruby", () -> {
                discardPurpleChips(p, 1);
                Chip b1 = supply.takeIngredient(ChipColor.BLACK, 1);
                if (b1 != null) p.addChipToBag(b1);
                p.addCurrentScore(1);
                p.addRubies(1);
            }));
            if (purpleCount >= 2) {
                opts.add(new ChoiceOption("Discard 2 Purple -> Green 1 + Blue 2 + 3 VP + Droplet +1", () -> {
                    discardPurpleChips(p, 2);
                    Chip g1 = supply.takeIngredient(ChipColor.GREEN, 1);
                    Chip b2 = supply.takeIngredient(ChipColor.BLUE, 2);
                    if (g1 != null) p.addChipToBag(g1);
                    if (b2 != null) p.addChipToBag(b2);
                    p.addCurrentScore(3);
                    moveDropletForward(p, 1);
                }));
            }
            if (purpleCount >= 3) {
                opts.add(new ChoiceOption("Discard 3 Purple -> Yellow 4 + 6 VP + 1 Ruby + Droplet +2", () -> {
                    discardPurpleChips(p, 3);
                    Chip y4 = supply.takeIngredient(ChipColor.YELLOW, 4);
                    if (y4 != null) p.addChipToBag(y4);
                    p.addCurrentScore(6);
                    p.addRubies(1);
                    moveDropletForward(p, 2);
                }));
            }
            opts.add(new ChoiceOption("Keep Purple chips in bag", () -> { }));
            openModal("GHOST'S BREATH (SET 2) — " + p.getName(), "Exchange drawn Purple chips:", opts, () -> resolveGreenAndPurpleChips(playerIdx + 1));
        } else if (set == 4 && purpleCount >= 1) {
            ArrayList<ChoiceOption> opts = new ArrayList<>();
            int targetUpgrade = purpleCount == 1 ? 2 : 4;
            int fromValue = purpleCount == 2 ? 2 : 1;
            for (PlacedChip pc : placed) {
                Chip ch = pc.getChip();
                boolean validColor = ch.getColor() != ChipColor.WHITE && ch.getColor() != ChipColor.ORANGE
                        && ch.getColor() != ChipColor.BLACK && ch.getColor() != ChipColor.PURPLE;
                if (validColor && (ch.getValue() == fromValue || (purpleCount == 2 && ch.getValue() == 1))) {
                    int upVal = (ch.getValue() == 1 && purpleCount < 3) ? 2 : 4;
                    if (supply.getRemaining(ch.getColor(), upVal) > 0) {
                        opts.add(new ChoiceOption("Upgrade " + ch + " -> " + ch.getColor() + " " + upVal, () -> {
                            p.getBag().getDrawnChips().remove(ch);
                            Chip up = supply.takeIngredient(ch.getColor(), upVal);
                            if (up != null) p.addChipToBag(up);
                        }));
                    }
                }
            }
            opts.add(new ChoiceOption("No upgrade", () -> { }));
            openModal("GHOST'S BREATH (SET 4) — " + p.getName(), "Upgrade 1 chip in your pot (Tier " + targetUpgrade + "):", opts, () -> resolveGreenAndPurpleChips(playerIdx + 1));
        } else {
            resolveGreenAndPurpleChips(playerIdx + 1);
        }
    }

    private void discardPurpleChips(Player p, int count) {
        int removed = 0;
        Iterator<Chip> it = p.getBag().getDrawnChips().iterator();
        while (it.hasNext() && removed < count) {
            if (it.next().getColor() == ChipColor.PURPLE) {
                it.remove();
                removed++;
            }
        }
    }

    private void finishPhaseCAndD() {
        // Phase C: rubies
        for (int i = 0; i < numPlayers; i++) {
            Player p = players.get(i);
            if (hasScoringRuby(p)) {
                p.addRubies(1);
                rubyEarned[i] = true;
                if (currentFortune != null) {
                    if (currentFortune.getRule() == FortuneRule.ITS_SHINING_EXTRA_BRIGHT) p.addRubies(1);
                    else if (currentFortune.getRule() == FortuneRule.LUCKY_DEVIL) p.addCurrentScore(2);
                }
            }
        }
        advanceExplosionOrVPCheck(0);
    }

    private void advanceExplosionOrVPCheck(int idx) {
        while (idx < numPlayers) {
            Player p = players.get(idx);
            boolean exploded = p.isExploded() || p.getPot().isExploded();
            if (exploded && !p.getPot().isExplosionProtected()) {
                promptPlayerIndex = idx;
                promptType = PromptType.EXPLOSION_REWARD;
                lastLog = p.getName() + " exploded! Choose KEEP VP or KEEP COINS.";
                return;
            }
            p.addCurrentScore(getScoringVP(p));
            idx++;
        }
        promptType = PromptType.NONE;
        promptPlayerIndex = -1;
        if (round == 9) {
            beginRefillAndTradePhase();
        } else {
            evaluationReadyForBuying = true;
            lastLog = "Evaluation complete! Click ENTER THE SHOP.";
        }
    }

    public void chooseExplosionReward(int playerIdx, boolean keepVP) {
        if (promptType != PromptType.EXPLOSION_REWARD || promptPlayerIndex != playerIdx) return;
        Player p = players.get(playerIdx);
        if (keepVP) {
            p.addCurrentScore(getScoringVP(p));
            playerCoins[playerIdx] = 0;
        } else {
            playerCoins[playerIdx] = getScoringCoins(p);
        }
        advanceExplosionOrVPCheck(playerIdx + 1);
    }

    // ---------------------------------------------------------------- Shopping & Phase F
    public int getPlayerCoins(Player p) {
        int idx = players.indexOf(p);
        return idx < 0 ? 0 : playerCoins[idx];
    }

    public int getPlayerCoins(int index) {
        return (index < 0 || index >= numPlayers) ? 0 : playerCoins[index];
    }

    public boolean purchaseChipInShop(Player player, ChipColor color, int value) {
        int index = players.indexOf(player);
        if (index < 0) return false;
        int cost = supply.getCost(color, value);
        if (cost < 0 || cost > playerCoins[index]) return false;
        Chip chip = supply.takeIngredient(color, value);
        if (chip == null) return false;
        player.addChipToBag(chip);
        playerCoins[index] -= cost;
        return true;
    }

    public void completeShoppingPhase() {
        evaluationReadyForBuying = false;
        beginRefillAndTradePhase();
    }

    public void beginRefillAndTradePhase() {
        promptType = PromptType.REFILL_OR_TRADE;
        boolean freeRefill = (currentFortune != null && currentFortune.getRule() == FortuneRule.MAGIC_POTION);
        for (int i = 0; i < numPlayers; i++) {
            Player p = players.get(i);
            if (freeRefill) p.refillFlask();
            refillDone[i] = (round == 9)
                    ? (p.getRubies() < 2 && playerCoins[i] < 5)
                    : (p.getRubies() < 2);
        }
        lastLog = (round == 9)
                ? "Final Turn: Trade 5 Coins or 2 Rubies for +1 VP!"
                : "End of Round: Spend 2 Rubies to move Droplet or Refill Flask.";
    }

    // choice: 0 = move droplet, 1 = refill flask, 2 = done, 3 = Round 9 +1 VP
    public void handleRefillOrTradeChoice(int playerIndex, int choice) {
        if (promptType != PromptType.REFILL_OR_TRADE || playerIndex < 0 || playerIndex >= numPlayers || refillDone[playerIndex]) return;
        Player p = players.get(playerIndex);
        if (choice == 0 && round != 9 && p.getDropletPos() < 53 && p.spendRubies(2)) {
            moveDropletForward(p, 1);
            if (p.getRubies() < 2) refillDone[playerIndex] = true;
        } else if (choice == 1 && round != 9 && !p.isFlaskFull() && p.spendRubies(2)) {
            p.refillFlask();
            if (p.getRubies() < 2) refillDone[playerIndex] = true;
        } else if (choice == 3 && round == 9) {
            if (playerCoins[playerIndex] >= 5) {
                playerCoins[playerIndex] -= 5;
                p.addCurrentScore(1);
            } else if (p.spendRubies(2)) {
                p.addCurrentScore(1);
            }
            if (playerCoins[playerIndex] < 5 && p.getRubies() < 2) refillDone[playerIndex] = true;
        } else {
            refillDone[playerIndex] = true;
        }
    }

    public boolean allRefillsDone() {
        for (boolean done : refillDone) {
            if (!done) return false;
        }
        return true;
    }

    // ---------------------------------------------------------------- Helpers & Getters
    public void moveDropletForward(Player p, int spaces) {
        int actual = Math.max(0, Math.min(spaces, 53 - p.getDropletPos()));
        if (actual > 0) p.moveDroplet(actual);
    }

    private void rollBonusDie(Player p, int index) {
        int roll = random.nextInt(5);
        dieRolls[index] = roll;
        switch (roll) {
            case 0 -> p.addCurrentScore(2);
            case 1 -> moveDropletForward(p, 1);
            case 2 -> {
                Chip o1 = supply.takeIngredient(ChipColor.ORANGE, 1);
                if (o1 != null) p.addChipToBag(o1);
            }
            case 3 -> p.addRubies(1);
            case 4 -> p.addCurrentScore(1);
        }
    }

    private void openModal(String title, String subtitle, ArrayList<ChoiceOption> options, Runnable afterEach) {
        modalTitle = title;
        modalSubtitle = subtitle;
        modalOptions.clear();
        for (ChoiceOption opt : options) {
            modalOptions.add(new ChoiceOption(opt.getLabel(), () -> {
                opt.execute();
                if (afterEach != null) afterEach.run();
            }));
        }
        promptType = PromptType.MODAL_CHOICE;
    }

    public void selectModalOption(int optionIndex) {
        if (promptType != PromptType.MODAL_CHOICE || optionIndex < 0 || optionIndex >= modalOptions.size()) return;
        ChoiceOption chosen = modalOptions.get(optionIndex);
        clearModal();
        chosen.execute();
    }

    private void clearModal() {
        modalTitle = "";
        modalSubtitle = "";
        modalOptions.clear();
        if (promptType == PromptType.MODAL_CHOICE) {
            promptType = PromptType.NONE;
        }
    }

    public ArrayList<Player> getWinners() {
        int bestVP = Integer.MIN_VALUE;
        int bestLastSpace = Integer.MIN_VALUE;
        ArrayList<Player> winners = new ArrayList<>();

        for (Player candidate : players) {
            int vp = candidate.getTotalScore() + candidate.getCurrentScore();
            int lastSpace = candidate.getPot().getLastSpace();

            if (vp > bestVP || (vp == bestVP && lastSpace > bestLastSpace)) {
                bestVP = vp;
                bestLastSpace = lastSpace;
                winners.clear();
                winners.add(candidate);
            } else if (vp == bestVP && lastSpace == bestLastSpace) {
                winners.add(candidate);
            }
        }
        return winners;
    }

    // Kept for callers that need one representative winner. Use getWinners()
    // when displaying the result so exact ties are shown as shared victories.
    public Player getWinner() {
        return getWinners().get(0);
    }

    public ArrayList<Player> getPlayers() { return players; }
    public IngredientsAndRubies getSupply() { return supply; }
    public Phase getPhase() { return phase; }
    public int getRound() { return round; }
    public int getSet() { return set; }
    public FortuneCard getCurrentFortune() { return currentFortune; }
    public String getLastLog() { return lastLog; }
    public PromptType getPromptType() { return promptType; }
    public int getPromptPlayerIndex() { return promptPlayerIndex; }
    public boolean isEvaluationReadyForBuying() { return evaluationReadyForBuying; }
    public int getDieRoll(int index) { return dieRolls[index]; }
    public boolean isRubyEarned(int index) { return rubyEarned[index]; }
    public boolean isRefillDone(int index) { return refillDone[index]; }
    public String getModalTitle() { return modalTitle; }
    public String getModalSubtitle() { return modalSubtitle; }
    public List<ChoiceOption> getModalOptions() { return Collections.unmodifiableList(modalOptions); }
}
