package back;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.util.*;

public class Potion {
    // Cauldron spaces 0..53 + overflow space 54 (spoon: 35 coins, 15 VP)
    private static final int[] COINS = {
            0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15,
            15, 16, 16, 17, 17, 18, 18, 19, 19, 20, 20, 21, 21, 22,
            22, 23, 23, 24, 24, 25, 25, 26, 26, 27, 27, 28, 28, 29,
            29, 30, 30, 31, 31, 32, 32, 33, 33, 33, 35
    };
    private static final int[] VPS = {
            0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 2, 2, 3, 3,
            3, 3, 4, 4, 4, 4, 5, 5, 5, 5, 6, 6, 6, 7,
            7, 7, 8, 8, 8, 9, 9, 9, 10, 10, 10, 11, 11, 11,
            12, 12, 12, 12, 13, 13, 13, 14, 14, 15, 15
    };
    private static final boolean[] RUBY_SPACE = {
            false, false, false, false, false, true, false, false, false, true,
            false, false, false, true, false, false, true, false, false, false,
            true, false, false, false, true, false, false, false, true, false,
            true, false, false, false, true, false, true, false, false, false,
            true, false, true, false, false, false, true, false, false, false,
            true, false, true, false, false
    };

    private ArrayList<PlacedChip> placedChips;
    private BufferedImage image;
    private int dropletPosition;
    private int ratOffset;
    private int currentPosition;
    private boolean exploded;

    // Set-specific and round-specific state
    private int blueShieldRemaining;
    private boolean explosionProtected;
    private boolean doubleNextChip;
    private final ArrayList<Chip> savedRedChips = new ArrayList<>();

    public Potion() {
        try {
            image = ImageIO.read(Objects.requireNonNull(Potion.class.getResource("/The Boards/Cauldron.png")));
        } catch (Exception e) {
            e.printStackTrace();
        }
        dropletPosition = 0;
        roundReset();
    }

    public void roundReset() {
        placedChips = new ArrayList<>();
        ratOffset = 0;
        currentPosition = dropletPosition;
        exploded = false;
        blueShieldRemaining = 0;
        explosionProtected = false;
        doubleNextChip = false;
        // Note: savedRedChips from Red Set 2 persist across rounds until used or returned to bag!
    }

    public int getPosition() {
        return currentPosition;
    }

    public ArrayList<PlacedChip> getPlacedChips() {
        return placedChips;
    }

    public ArrayList<Chip> getSavedRedChips() {
        return savedRedChips;
    }

    public int getDropletPosition() {
        return dropletPosition;
    }

    public void moveDroplet(int s) {
        dropletPosition = Math.max(0, Math.min(53, dropletPosition + s));
        if (placedChips.isEmpty()) {
            currentPosition = getStartSpace();
        }
    }

    public int getRatOffset() {
        return ratOffset;
    }

    public void setRatOffset(int offset) {
        ratOffset = Math.max(0, offset);
        if (placedChips.isEmpty()) {
            currentPosition = getStartSpace();
        }
    }

    public int getStartSpace() {
        return Math.min(53, dropletPosition + ratOffset);
    }

    public int getLastSpace() {
        if (placedChips.isEmpty()) {
            return getStartSpace();
        }
        return placedChips.get(placedChips.size() - 1).getPosition();
    }

    public int getScoringSpace() {
        return Math.min(54, getLastSpace() + 1);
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
        return COINS[Math.max(0, Math.min(54, space))];
    }

    public static int getVPsForSpace(int space) {
        return VPS[Math.max(0, Math.min(54, space))];
    }

    public static boolean hasRubyForSpace(int space) {
        return RUBY_SPACE[Math.max(0, Math.min(54, space))];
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

    public int getExplosionThreshold(int set, FortuneCard activeFortune) {
        int base = 7;
        if (activeFortune != null && activeFortune.getRule() == FortuneRule.LIVING_IN_LUXURY) {
            base = 9;
        }
        if (set == 3) {
            int yellowCount = countIngredient(ChipColor.YELLOW);
            if (yellowCount >= 3) base += 2;
            else if (yellowCount >= 1) base += 1;
        }
        return base;
    }

    public int getExplosionThreshold(int set) {
        return getExplosionThreshold(set, null);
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
            PlacedChip last = placedChips.get(placedChips.size() - 1);
            int nextPos = Math.min(53, last.getPosition() + spaces);
            last.setPosition(nextPos);
            currentPosition = nextPos;
        }
    }

    public String placeChip(Chip c, Player p, int set, FortuneCard activeFortune) {
        StringBuilder log = new StringBuilder();
        if (placedChips.isEmpty()) {
            currentPosition = getStartSpace();
        }

        // Red Set 2: drawn red chips are set aside next to the pot to be placed after stopping
        if (set == 2 && c.getColor() == ChipColor.RED) {
            savedRedChips.add(c);
            log.append(p.getName()).append(" set aside a Red ").append(c.getValue()).append(" chip for after stopping. ");
            return log.toString();
        }

        int move = c.getValue();

        // Blue Fortune: PUMPKIN_PATCH_PARTY (+1 space for orange chips)
        if (c.getColor() == ChipColor.ORANGE && activeFortune != null
                && activeFortune.getRule() == FortuneRule.PUMPKIN_PATCH_PARTY) {
            move += 1;
            log.append("Pumpkin Patch Party: Orange chip moves +1 extra space. ");
        }

        // Red Set 4: after >= 1 red chip is in pot, every white 1-chip moves 2 spaces
        if (set == 4 && c.getColor() == ChipColor.WHITE && c.getValue() == 1) {
            if (countIngredient(ChipColor.RED) >= 1) {
                move = 2;
                log.append("Red Set 4: White 1 moves 2 spaces. ");
            }
        }

        // Red Set 1: +1 space if 1-2 orange chips in pot, +2 if 3+ orange chips in pot
        if (set == 1 && c.getColor() == ChipColor.RED) {
            int orangeCount = countIngredient(ChipColor.ORANGE);
            if (orangeCount >= 3) {
                move += 2;
                log.append("Red Set 1: Red moves +2 spaces (3+ pumpkins). ");
            } else if (orangeCount >= 1) {
                move += 1;
                log.append("Red Set 1: Red moves +1 space (1-2 pumpkins). ");
            }
        }

        // Red Set 3: if previous chip was white, add its value to red chip's movement
        if (set == 3 && c.getColor() == ChipColor.RED && !placedChips.isEmpty()) {
            PlacedChip last = placedChips.get(placedChips.size() - 1);
            if (last.getChip().getColor() == ChipColor.WHITE) {
                move += last.getChip().getValue();
                log.append("Red Set 3: Red moves +").append(last.getChip().getValue()).append(" spaces. ");
            }
        }

        // Yellow Set 1: if previous chip was white, put that white chip back in the bag
        if (set == 1 && c.getColor() == ChipColor.YELLOW && !placedChips.isEmpty()) {
            PlacedChip last = placedChips.get(placedChips.size() - 1);
            if (last.getChip().getColor() == ChipColor.WHITE) {
                placedChips.remove(placedChips.size() - 1);
                p.getBag().returnChip(last.getChip());
                log.append("Yellow Set 1: Returned previous White ").append(last.getChip().getValue()).append(" to bag. ");
            }
        }

        // Yellow Set 4: 1st yellow +1, 2nd +2, 3rd +3
        if (set == 4 && c.getColor() == ChipColor.YELLOW) {
            int yellowCount = countIngredient(ChipColor.YELLOW);
            if (yellowCount < 3) {
                move += (yellowCount + 1);
                log.append("Yellow Set 4: Yellow moves +").append(yellowCount + 1).append(" extra spaces. ");
            }
        }

        // Yellow Set 2: previous yellow doubled this chip's movement
        if (doubleNextChip) {
            move *= 2;
            doubleNextChip = false;
            log.append("Yellow Set 2: Movement doubled to ").append(move).append("! ");
        }

        int targetPosition = Math.min(53, currentPosition + move);
        placedChips.add(new PlacedChip(c, targetPosition));
        currentPosition = targetPosition;

        // Yellow Set 2: prime doubling for the next chip
        if (set == 2 && c.getColor() == ChipColor.YELLOW) {
            doubleNextChip = true;
            log.append("Yellow Set 2: Next chip will move twice as far. ");
        }

        // Blue Set 3 and Set 4: immediate bonus if placed on a ruby space
        if (c.getColor() == ChipColor.BLUE && hasRubyForSpace(targetPosition)) {
            if (set == 3) {
                p.addRubies(1);
                log.append("Blue Set 3: Landed on ruby space -> +1 Ruby! ");
            } else if (set == 4) {
                p.addCurrentScore(c.getValue());
                log.append("Blue Set 4: Landed on ruby space -> +").append(c.getValue()).append(" VP! ");
            }
        }

        // Check explosion
        int limit = getExplosionThreshold(set, activeFortune);
        if (getWhiteSum() > limit) {
            exploded = true;
            if (blueShieldRemaining > 0) {
                explosionProtected = true;
                log.append("Pot exploded, but Blue Set 2 protects BOTH VP and Coins! ");
            } else {
                log.append("BOOM! Pot exploded (White sum ").append(getWhiteSum()).append(" > ").append(limit).append(")! ");
            }
        }

        // Update Blue Set 2 shield counter
        if (blueShieldRemaining > 0) {
            blueShieldRemaining--;
        }
        if (set == 2 && c.getColor() == ChipColor.BLUE) {
            blueShieldRemaining = c.getValue();
            log.append("Blue Set 2: Protected for the next ").append(c.getValue()).append(" chip(s). ");
        }

        return log.toString();
    }

    public String placeChip(Chip c, Player p, int set) {
        return placeChip(c, p, set, null);
    }

    // Used at the end of brewing for Red Set 2 saved chips
    public void placeSavedRedChip(int savedIndex, Player p, int set) {
        if (savedIndex < 0 || savedIndex >= savedRedChips.size()) return;
        Chip c = savedRedChips.remove(savedIndex);
        if (placedChips.isEmpty()) {
            currentPosition = getStartSpace();
        }
        int targetPosition = Math.min(53, currentPosition + c.getValue());
        placedChips.add(new PlacedChip(c, targetPosition));
        currentPosition = targetPosition;
        p.getBag().getDrawnChips().add(c);
    }

    public void returnSavedRedChipToBag(int savedIndex, Player p) {
        if (savedIndex < 0 || savedIndex >= savedRedChips.size()) return;
        Chip c = savedRedChips.remove(savedIndex);
        p.getBag().addChip(c);
    }

    public Chip removeLastChipIfWhite(Bag bag) {
        if (placedChips.isEmpty() || exploded) {
            return null;
        }
        PlacedChip last = placedChips.get(placedChips.size() - 1);
        if (last.getChip().getColor() == ChipColor.WHITE) {
            placedChips.remove(placedChips.size() - 1);
            bag.returnChip(last.getChip());
            currentPosition = getLastSpace();
            return last.getChip();
        }
        return null;
    }
}
