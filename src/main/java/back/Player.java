package back;

import java.util.TreeMap;

public class Player {
    private String name;
    private TreeMap<Integer, Integer> chips; // key: chip value, value: number of chips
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

    public int getShopCoins() {
        return shopCoins;
    }

    public void setShopCoins(int coins) {
        shopCoins = coins;
    }

    public boolean spendShopCoins(int amount) {
        if (amount <= shopCoins) {
            shopCoins -= amount;
            return true;
        }
        return false;
    }

    public int getChipsPurchased() {
        return chipsPurchased;
    }

    public void addPurchase() {
        chipsPurchased++;
    }

    public void resetPurchases() {
        chipsPurchased = 0;
    }

    public Player(String name, int s) {
        this.name = name;
        chips = new TreeMap<Integer, Integer>();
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
        ratStonePos = 0;
    }

    void restartBrewing(int startingRubies, int startingTotalScore, boolean startingFlaskFull) {
        bag.roundReset();
        pot.roundReset();
        pot.startBrewing(ratTails);
        rubies = startingRubies;
        totalScore = startingTotalScore;
        flaskFull = startingFlaskFull;
        exploded = false;
    }

    public String placeInPot(Chip chip) {
        return pot.placeChip(chip, this, set);
    }
    public void moveDroplet(int spaces) {
        dropletPos = Math.clamp(dropletPos + spaces, 0, 53);
        pot.setDropletPosition(dropletPos);
    }
    public boolean spendRubies(int amount) {
        if (rubies >= amount) {
            rubies -= amount;
            return true;
        }
        return false;
    }
    public int getBagSize() {
        return bag.getAvailableChips().size();
    }
    public int getCurrentPosition() {
        return pot.getPosition();
    }
    public void refillFlask() {
        flaskFull = true;
    }
    public void useFlask() {
        flaskFull = false;
    }
    public void addRubies(int amount) {
        rubies += amount;
    }
    public void setRatTails(int amount) {
        ratTails = amount;
    }
    public void explode() {
        exploded = true;
    }
    public void stopDrawing() {
        stopped = true;
    }
    public void setRatStonePos(int pos) {
        ratStonePos = pos;
    }
    public void setIsRollDie(boolean isRollDie) {
        this.isRollDie = isRollDie;
    }
    public void setRecievesVP(boolean recievesVP) {
        this.recievesVP = recievesVP;
    }
    public void setRecievesCoins(boolean recievesCoins) {
        this.recievesCoins = recievesCoins;
    }
    //getters
    public String getName() {return name;}
    public TreeMap<Integer, Integer> getChips() {return chips;}
    public Potion getPot() {return pot;}
    public int getCurrentScore() {return currentScore;}
    public int getTotalScore() {return totalScore;}
    public boolean isFlaskFull() {return flaskFull;}
    public int getRubies() {return rubies;}
    public int getRatTails() {return ratTails;}
    public boolean isExploded() {return exploded;}
    public boolean isStopped() {return stopped;}
    public int getDropletPos() {return dropletPos;}
    public int getRatStonePos() {return ratStonePos;}
    public boolean isRollDie() {return isRollDie;}
    public boolean isRecievesVP() {return recievesVP;}
    public boolean isRecievesCoins() {return recievesCoins;}
    public Bag getBag() {return bag;}

    public void addChipToBag(Chip c) {
        bag.addChip(c);
    }
    public void addCurrentScore(int s) {
        currentScore += s;
    }
    public void addTotalScore(int s) {
        totalScore += s;
    }
}