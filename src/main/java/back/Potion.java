package back;

import java.util.*;

public class Potion {
    //potion board values
    private static final int[] COINS = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 15, 16, 16, 17, 17, 18, 18, 19, 19, 20, 20, 21, 21, 22, 22, 23, 23, 24, 24, 25, 25, 26, 26, 27, 27, 28, 28, 29, 29, 30, 30, 31, 31, 32, 32, 33, 33, 35};
    private static final int[] VPS = {0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 3, 3, 4, 4, 4, 4, 5, 5, 5, 5, 6, 6, 6, 7, 7, 7, 8, 8, 8, 9, 9, 9, 10, 10, 10, 11, 11, 11, 12, 12, 12, 12, 13, 13, 13, 14, 14, 15};
    private static final boolean[] RUBY_SPACE = {false, false, false, false, false, true, false, false, false, true, false, false, false, true, false, false, true, false, false, false, true, false, false, false, true, false, false, false, true, false, true, false, false, false, true, false, true, false, false, false, true, false, true, false, false, false, true, false, false, false, true, false, true, false};
    ArrayList<PlacedChip> placedChips;
    int dropletPosition;
    int startSpace;
    int ratOffset;
    int currentPosition;
    boolean exploded;

    //set rules
    int blueShieldRemaining;
    boolean explosionProtected;
    boolean doubleNextChip;
    public Potion() {
        roundReset();
    }
    public void roundReset() {
        placedChips = new ArrayList<>();
        startBrewing(0);
        exploded = false;
        blueShieldRemaining = 0;
        explosionProtected = false;
        doubleNextChip = false;
    }
    public int getPosition() {
        return currentPosition;
    }
    public ArrayList<PlacedChip> getPlacedChips() {
        return placedChips;
    }
    void setDropletPosition(int position) {
        dropletPosition = position;
    }
    void startBrewing(int offset) {
        ratOffset = offset;
        startSpace = Math.min(53, dropletPosition + offset);
        currentPosition = startSpace;
    }
    public int getRatOffset() {
        return ratOffset;
    }
    public void setRatOffset(int offset) {
        startBrewing(offset);
    }
    public int getStartSpace() {
        return startSpace;
    }
    public int getLastSpace() {
        return currentPosition;
    }
    public int getScoringSpace() {
        return Math.min(53, getLastSpace() + 1);
    }
    public int getCoins() {
        return COINS[getScoringSpace()];
    }
    public int getVPs() {
        return VPS[getScoringSpace()];
    }
    public boolean hasRuby() {
        return RUBY_SPACE[getScoringSpace()];

    }
    public static int getCoinsForSpace(int space) {
        return COINS[Math.clamp(space, 0, 53)];
    }
    public static int getVPsForSpace(int space) {
        return VPS[Math.clamp(space, 0, 53)];
    }
    public static boolean hasRubyForSpace(int space) {
        return RUBY_SPACE[Math.clamp(space, 0, 53)];
    }
    public int getWhiteSum() {
        int sum = 0;
        for (PlacedChip pc : placedChips) {
            if (pc.getChip().getColor() == ChipColor.WHITE) {
                sum += pc.getChip().getValue();
            }
        }
        return sum;
    }
    public int getExplosionThreshold(int set) {
        if (set == 3) {
            int yellowCount = countIngredient(ChipColor.YELLOW);
            if (yellowCount >= 3)
                return 9;
            if (yellowCount >= 1)
                return 8;
        }
        return 7;
    }
    public int countIngredient(ChipColor color) {
        int count = 0;
        for (PlacedChip pc : placedChips) {
            if (pc.getChip().getColor() == color) {
                count++;
            }
        }
        return count;
    }
    public boolean isExploded() {
        return exploded;
    }
    public boolean isExplosionProtected() {
        return explosionProtected;
    }
    public void advanceLastChip(int spaces) {
        if (!placedChips.isEmpty()) {
            PlacedChip last = placedChips.getLast();
            currentPosition = Math.min(53, last.getPosition() + spaces);
            last.setPosition(currentPosition);
        }
    }
    public String placeChip(Chip c, Player p, int set) {
        return placeChip(c, p, set, 0, 7);
    }

    String placeChip(Chip c, Player p, int set, int extraMovement, int minimumExplosionThreshold) {
        StringBuilder log = new StringBuilder();
        int move = c.getValue() + extraMovement;

        //red set 4
        if (set == 4 &&  c.getColor() == ChipColor.WHITE && c.getValue() == 1) {
            if (countIngredient(ChipColor.RED) >= 1) {
                move = 2;
                log.append("Red set 4: White 1 chip moves 2 spaces because a red chip is present. ");
            }
        }
        //red set 1
        if (set == 1 && c.getColor() == ChipColor.RED) {
            int orangeCount = countIngredient(ChipColor.ORANGE);
            if (orangeCount >= 3) {
                move += 2;
                log.append("Red set 1: Red chip moves 2 extra spaces because 3 or more orange chips are present. ");
            } else if (orangeCount >= 1) {
                move += 1;
                log.append("Red set 1: Red chip moves 1 extra space because at least 1 orange chip is present. ");
            }
        }
        //red set 3
        if (set == 3 && c.getColor() == ChipColor.RED && !placedChips.isEmpty()) {
            PlacedChip last = placedChips.getLast();
            if (last.getChip().getColor() == ChipColor.WHITE) {
                move += last.getChip().getValue();
                log.append("Red set 3: Red chip moves extra spaces equal to the value of the last placed white chip. ");
            }
        }
        //yellow set 1
        if (set == 1 && c.getColor() == ChipColor.YELLOW && !placedChips.isEmpty()) {
            PlacedChip last = placedChips.getLast();
            if (last.getChip().getColor() == ChipColor.WHITE) {
                placedChips.removeLast();
                p.getBag().returnChip(last.getChip());
                log.append("Yellow set 1: Last placed white chip is removed and returned to the player's bag. ");
            }
        }
        //yellow set 4
        if (set == 4 && c.getColor() == ChipColor.YELLOW) {
            int yellowCount = countIngredient(ChipColor.YELLOW);
            if (yellowCount < 3) {
                move += yellowCount + 1;
            }
        }
        //yellow set 2
        if (doubleNextChip) {
            move *= 2;
            doubleNextChip = false;
            log.append("Yellow set 2: Next chip's movement is doubled. ");
        }
        int targetPosition = Math.min(53, currentPosition + move);
        placedChips.add(new PlacedChip(c, targetPosition));
        currentPosition = targetPosition;

        //yellow set 2 for next chip
        if (set == 2 && c.getColor() == ChipColor.YELLOW) {
            doubleNextChip = true;
            log.append("Yellow set 2: Next chip's movement will be doubled. ");
        }

        //blue set 3 and 4
        if (c.getColor() == ChipColor.BLUE && hasRubyForSpace(targetPosition)) {
            if (set == 3) {
                p.addRubies(1);
                log.append("Blue set 3: Player gains 1 ruby for placing a blue chip on a ruby space. ");
            } else if (set == 4) {
                p.addTotalScore(c.getValue());
                log.append("Blue set 4: Player gains ").append(c.getValue()).append(" victory points for placing a blue chip on a ruby space. ");
            }
        }
        //check explosion
        int limit = Math.max(minimumExplosionThreshold, getExplosionThreshold(set));
        if (getWhiteSum() > limit) {
            exploded = true;
            if (blueShieldRemaining > 0) {
                explosionProtected = true;
                log.append("Explosion protected by blue shield. ");
            } else {
                log.append("Potion exploded! ");
            }
        }
        //update blue set 2 shield counter
        if (blueShieldRemaining > 0) {
            blueShieldRemaining--;
        }
        if (set == 2 && c.getColor() == ChipColor.BLUE) {
            blueShieldRemaining = c.getValue();
            log.append("Blue set 2: Player gains a shield for the next").append(c.getValue()).append(" chip(s)!]");
        }
        return log.toString();
    }

    public Chip removeLastChipIfWhite(Bag bag) {
        if (placedChips.isEmpty() || exploded) {
            return null;
        }
        PlacedChip last = placedChips.getLast();
        if (last.getChip().getColor() == ChipColor.WHITE) {
            placedChips.removeLast();
            currentPosition = placedChips.isEmpty() ? startSpace : placedChips.getLast().getPosition();
            bag.returnChip(last.getChip());
            return last.getChip();
        }

        return null;
    }
}