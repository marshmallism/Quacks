package back;

import java.awt.image.BufferedImage;
import java.util.*;

public class FortuneCard {
    private final FortuneType type;
    private final FortuneRule rule;
    private final BufferedImage image;

    public FortuneCard(FortuneType type, FortuneRule rule, BufferedImage image) {
        this.type = type;
        this.rule = rule;
        this.image = image;
    }

    public FortuneType getType() {
        return type;
    }

    public FortuneRule getRule() {
        return rule;
    }

    public BufferedImage getImage() {
        return image;
    }

    // purple = happens right away, blue = lasts the whole round or triggers at the end
    public boolean isImmediate() {
        return type == FortuneType.PURPLE;
    }

    public boolean isPurple() {
        return type == FortuneType.PURPLE;
    }

    public boolean isBlue() {
        return type == FortuneType.BLUE;
    }

    // readable text so the UI or console can just print the card
    public String getDescription() {
        switch (rule) {
            // purple (immediate)
            case A_GOOD_START:
                return "Everyone rolls the bonus die once and gets the result.";
            case AN_OPPORTUNISTIC_MOMENT:
                return "Draw 4 chips. You can trade one for the next-higher value of the same color. If you can't, take a green 1. Put the rest back.";
            case RAT_INFESTATION:
                return "Double the number of rat tails everyone gets this round.";
            case CHOOSE_WISELY:
                return "Choose: take any one 4-chip OR gain 1 VP for each rat tail you'll get this round.";
            case YOU_ONLY_GET_TO_CHOOSE_ONE:
                return "Choose one: take 1 black chip, any one 2-chip, or 3 rubies.";
            case ROLL_THE_DIE:
                return "Everyone rolls the bonus die once.";
            case BEGINNERS_BONUS:
                return "Whoever has the fewest victory points gets a green 1-chip.";
            case RATS_ARE_YOUR_FRIENDS:
                return "Choose: use your rat stone normally, or skip 1–3 rat tails and take that many rubies instead.";
            case WHEEL_AND_DEAL:
                return "Everyone draws 5 chips. Lowest total gets a blue 2-chip. Everyone else gets 1 ruby. Put the drawn chips back.";
            case LESS_IS_MORE:
                return "Draw 4 chips. Trade one for the next-higher value of the same color if you can; otherwise take a green 1. Put the rest back.";
            case JUST_IN_TIME:
                return "Choose: take 4 victory points OR remove one white 1-chip from your bag.";
            case THE_POT_IS_FILLING_UP:
                return "Move your droplet 1 space forward.";
            case CHARITY:
                return "You may spend 1 ruby to take any one 1-chip (not purple or black).";

            // blue (round-long / end of round)
            case THE_POT_IS_FULL:
                return "If your pot doesn't explode this round, gain 1 extra victory point.";
            case WELL_STIRRED:
                return "Once this round you may rearrange the chips already in your pot.";
            case LIVING_IN_LUXURY:
                return "If you land on a ruby space this round, take 2 rubies instead of 1.";
            case A_SECOND_CHANCE:
                return "Once this round you may draw an extra chip that doesn't count toward the explosion total.";
            case STRONG_INGREDIENT:
                return "Once this round you may draw a chip without placing it; its action doesn't trigger and it can't cause an explosion.";
            case SEASONED_PERFECTLY:
                return "Green chips score as if they were one value higher this round.";
            case SCHADENFREUDE:
                return "Whenever another player explodes this round, you gain 1 ruby.";
            case ITS_SHINING_EXTRA_BRIGHT:
                return "Ruby spaces also give you 1 extra victory point this round.";
            case LUCKY_DEVIL:
                return "If you explode this round you still get to roll the bonus die (if you would have qualified).";
            case PUMPKIN_PATCH_PARTY:
                return "Orange chips move one extra space this round.";
            case MAGIC_POTION:
                return "At the end of the round, if you didn't explode, move your droplet 1 space forward.";

            default:
                return rule.name();
        }
    }

    // only the fully automatic purple effects live here
    // anything that needs a player choice belongs in QuacksGame / the UI
    public void applyImmediate(ArrayList<Player> players) {
        if (!isImmediate() || players == null) return;

        switch (rule) {
            case THE_POT_IS_FILLING_UP:
                for (Player p : players) {
                    p.moveDroplet(1);
                }
                break;

            case BEGINNERS_BONUS:
                int lowest = Integer.MAX_VALUE;
                for (Player p : players) {
                    if (p.getTotalScore() < lowest) {
                        lowest = p.getTotalScore();
                    }
                }
                for (Player p : players) {
                    if (p.getTotalScore() == lowest) {
                        p.addChipToBag(new Chip(ChipColor.GREEN, 1));
                    }
                }
                break;

            case RAT_INFESTATION:
                // game state should just double rat tails when it calculates them this round
                break;

            default:
                // choice-based cards stay empty on purpose
                break;
        }
    }

    @Override
    public String toString() {
        return "[" + type.name() + "] " + rule.name() + " – " + getDescription();
    }
}