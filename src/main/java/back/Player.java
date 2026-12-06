package back;

import java.util.TreeMap;

public class Player {
    private String name;
    private TreeMap<Integer, Integer> chips;
    private Potion pot;
    private int currentScore;
    private int totalScore;
    private boolean flaskFull;
    private int rubies;
    private int ratTails;
    private boolean exploded;
    private boolean stopped;
    private int dropletPos;
    private int ratStonePos;
    private boolean isRollDie;
    private boolean recievesVP;
    private boolean recievesCoins;
    private Bag bag;
    private int set;
    private int shopCoins;
    private int chipsPurchased;
    private boolean usedWellStirred;
    private boolean usedSecondChance;

    public Player(String name, int s) {
        this.name = name;
        chips = new TreeMap<>();
        pot = new Potion();
        flaskFull = true;
        rubies = 1;
        bag = new Bag();
        set = s;
    }

    public void roundReset() {
        bag.roundReset();
        pot.roundReset();
        totalScore += currentScore;
        currentScore = 0;
        stopped = false;
        exploded = false;
        ratTails = 0;
        ratStonePos = dropletPos;
        usedWellStirred = false;
        usedSecondChance = false;
        resetPurchases();
    }

    // Commit the final round without clearing the final cauldron state.
    public void finishGameRound() {
        totalScore += currentScore;
        currentScore = 0;
    }

    public void restartRoundForSecondChance() {
        bag.roundReset();
        int savedDroplet = pot.getDropletPosition();
        int savedRat = pot.getRatOffset();
        pot.roundReset();
        pot.moveDroplet(savedDroplet - pot.getDropletPosition());
        pot.setRatOffset(savedRat);
        stopped = false;
        exploded = false;
        usedSecondChance = true;
    }

    public String placeInPot(Chip chip, FortuneCard activeFortune) {
        return pot.placeChip(chip, this, set, activeFortune);
    }

    public String placeInPot(Chip chip) {
        return pot.placeChip(chip, this, set, null);
    }

    public void moveDroplet(int spaces) {
        dropletPos = Math.max(0, Math.min(53, dropletPos + spaces));
        pot.moveDroplet(spaces);
        ratStonePos = Math.min(53, dropletPos + ratTails);
    }

    public boolean spendRubies(int amount) {
        if (rubies >= amount) {
            rubies -= amount;
            return true;
        }
        return false;
    }

    public int getShopCoins() { return shopCoins; }
    public void setShopCoins(int coins) { shopCoins = coins; }
    public boolean spendShopCoins(int amount) {
        if (amount <= shopCoins) {
            shopCoins -= amount;
            return true;
        }
        return false;
    }
    public int getChipsPurchased() { return chipsPurchased; }
    public void addPurchase() { chipsPurchased++; }
    public void resetPurchases() { chipsPurchased = 0; }

    public int getBagSize() { return bag.getAvailableChips().size(); }
    public int getCurrentPosition() { return pot.getPosition(); }
    public void refillFlask() { flaskFull = true; }
    public void useFlask() { flaskFull = false; }
    public void addRubies(int amount) { rubies += amount; }

    public void setRatTails(int amount) {
        ratTails = Math.max(0, amount);
        pot.setRatOffset(ratTails);
        ratStonePos = Math.min(53, dropletPos + ratTails);
    }

    public void explode() { exploded = true; }
    public void stopDrawing() { stopped = true; }
    public void setRatStonePos(int pos) { ratStonePos = pos; }
    public void setIsRollDie(boolean isRollDie) { this.isRollDie = isRollDie; }
    public void setRecievesVP(boolean recievesVP) { this.recievesVP = recievesVP; }
    public void setRecievesCoins(boolean recievesCoins) { this.recievesCoins = recievesCoins; }

    public boolean hasUsedWellStirred() { return usedWellStirred; }
    public void setUsedWellStirred(boolean used) { usedWellStirred = used; }
    public boolean hasUsedSecondChance() { return usedSecondChance; }

    //getters
    public String getName() { return name; }
    public TreeMap<Integer, Integer> getChips() { return chips; }
    public Potion getPot() { return pot; }
    public int getCurrentScore() { return currentScore; }
    public int getTotalScore() { return totalScore; }
    public boolean isFlaskFull() { return flaskFull; }
    public int getRubies() { return rubies; }
    public int getRatTails() { return ratTails; }
    public boolean isExploded() { return exploded; }
    public boolean isStopped() { return stopped; }
    public int getDropletPos() { return dropletPos; }
    public int getRatStonePos() { return ratStonePos; }
    public boolean isRollDie() { return isRollDie; }
    public boolean isRecievesVP() { return recievesVP; }
    public boolean isRecievesCoins() { return recievesCoins; }
    public Bag getBag() { return bag; }

    public void addChipToBag(Chip c) { bag.addChip(c); }
    public void addCurrentScore(int s) { currentScore += s; }
    public void addTotalScore(int s) { totalScore += s; }
}
