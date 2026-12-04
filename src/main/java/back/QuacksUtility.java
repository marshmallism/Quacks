package back;
import java.util.*;

public class QuacksUtility
{


    // A rat symbol sits on the gap after each of these VP spaces. The track wraps after 50.
    private static final int[] RAT_TAIL_AFTER = {
            1, 4, 7, 10, 12, 14, 16, 18, 20, 22, 24, 26, 28, 30, 32, 34, 37, 38, 40, 42, 44, 48
    };

    public int calculateRatTails(Player player, Player leader) {
        if (player == null || leader == null) return 0;
        return Math.max(0, ratTailsBefore(leader.getTotalScore()) - ratTailsBefore(player.getTotalScore()));
    }

    private int ratTailsBefore(int score) {
        if (score <= 0) return 0;
        int tails = (score / 50) * RAT_TAIL_AFTER.length;
        int position = score % 50;
        for (int gap : RAT_TAIL_AFTER) {
            if (gap >= position) break;
            tails++;
        }
        return tails;
    }

    // flask can only be used right after drawing a white chip
    // and only if that white chip didn't already blow the pot up
    // flask also has to still be on the full side
    public boolean canUseFlask(Player p)
    {
        if (p == null || !p.isFlaskFull() || p.isExploded() || p.getPot().isExploded()) {
            return false;
        }
        Potion pot = p.getPot();
        ArrayList<PlacedChip> placed = pot.getPlacedChips();
        if (placed == null || placed.isEmpty()) return false;
        PlacedChip last = placed.get(placed.size() - 1);
        return last.getChip().getColor() == ChipColor.WHITE;
    }

    // empty flask + at least 2 rubies = can refill it (happens at the end of the round)
    public boolean canRefillFlask(Player p)
    {
        return p != null && !p.isFlaskFull() && p.getRubies() >= 2;
    }

    // basic check for bonus die: pot didn't explode
    // the actual "who actually gets to roll" logic is in getBonusDieWinners
    public boolean isBonusDieEligible(Player p)
    {
        return p != null && !p.isExploded() && !p.getPot().isExploded();
    }

    // finds who gets to roll the bonus die
    // prospectus rule: must not have exploded, must have the highest-valued scoring space
    // if two people have the same value printed on their space, the one farther along the track wins
    // if still tied after that, both get to roll
    public ArrayList<Player> getBonusDieWinners(ArrayList<Player> players)
    {
        ArrayList<Player> winners = new ArrayList<>();
        if (players == null || players.isEmpty()) return winners;

        int bestVP = -1;
        int bestPosition = -1;

        // first pass: find the best VP value among non-exploded players
        for (Player p : players) {
            if (isBonusDieEligible(p)) {
                int vp = p.getPot().getVPs();
                if (vp > bestVP) {
                    bestVP = vp;
                }
            }
        }
        if (bestVP < 0) return winners;

        // second pass: among those with the best VP, find the furthest position
        for (Player p : players) {
            if (isBonusDieEligible(p) && p.getPot().getVPs() == bestVP) {
                int pos = p.getPot().getScoringSpace();
                if (pos > bestPosition) {
                    bestPosition = pos;
                }
            }
        }

        // anyone who matches both the best VP and the furthest position gets to roll
        for (Player p : players) {
            if (isBonusDieEligible(p)
                    && p.getPot().getVPs() == bestVP
                    && p.getPot().getScoringSpace() == bestPosition) {
                winners.add(p);
            }
        }
        return winners;
    }

    // counts how many chips of a given color are currently in the player's bag
    // (both the ones still available and the ones already drawn this round)
    // color string is case-insensitive, has to match ChipColor names
    public int countChipsByColor(Player p, String color)
    {
        if (p == null || color == null || p.getBag() == null) return 0;
        ChipColor target;
        try {
            target = ChipColor.valueOf(color.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return 0;
        }
        int count = 0;
        Bag bag = p.getBag();
        for (Chip c : bag.getAvailableChips()) {
            if (c.getColor() == target) count++;
        }
        for (Chip c : bag.getDrawnChips()) {
            if (c.getColor() == target) count++;
        }
        return count;
    }

    // simple check: does this player have any coins from their scoring space this round?
    // actual buying also needs the right ingredient book to be unlocked and chips still left in the supply
    public boolean canPurchaseChip(Player p) {
        if (p == null) return false;
        return p.getShopCoins() > 0;
    }
    // got rid of ingredient method cuz no ingredient class

    // puts every chip that was sitting in the pot back into the bag at the end of the round
    public void returnPotChipsToBag(Player p)
    {
        if (p == null || p.getPot() == null || p.getBag() == null) return;
        Potion pot = p.getPot();
        ArrayList<PlacedChip> placed = pot.getPlacedChips();
        if (placed == null) return;
        Bag bag = p.getBag();
        for (PlacedChip pc : placed) {
            if (pc != null && pc.getChip() != null) {
                bag.addChip(pc.getChip());
            }
        }
        placed.clear();
    }

    // end of game: 5 coins = 1 vp (leftover coins just disappear)
    public int convertCoinsToVictoryPoints(int coins)
    {
        return Math.max(0, coins) / 5;
    }

    // end of game: 2 rubies = 1 vp
    public int convertRubiesToVictoryPoints(int rubies)
    {
        return Math.max(0, rubies) / 2;
    }

    // player decided to stop drawing this round
    public void stopDrawing(Player p)
    {
        if (p != null) {
            p.stopDrawing();
        }
    }

    // actually uses the flask if the rules allow it
    // returns the last white chip to the bag and flips the flask to empty
    public void useFlask(Player p)
    {
        if (!canUseFlask(p)) return;
        Potion pot = p.getPot();
        Bag bag = p.getBag();
        Chip returned = pot.removeLastChipIfWhite(bag);
        if (returned != null) {
            p.useFlask();
        }
    }


}