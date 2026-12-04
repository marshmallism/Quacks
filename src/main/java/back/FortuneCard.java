package back;

import java.awt.image.BufferedImage;
import java.util.Locale;

public class FortuneCard {
    private final FortuneType type;
    private final FortuneRule rule;
    private final BufferedImage image;

    public FortuneCard(FortuneType type, FortuneRule rule, BufferedImage image) {
        this.type = type;
        this.rule = rule;
        this.image = image;
    }

    public FortuneType getType() { return type; }
    public FortuneRule getRule() { return rule; }
    public BufferedImage getImage() { return image; }
    public boolean isImmediate() { return isPurple(); }
    public boolean isPurple() { return type == FortuneType.PURPLE; }
    public boolean isBlue() { return type == FortuneType.BLUE; }

    public String getTitle() {
        return switch (rule) {
            case YOU_ONLY_GET_TO_CHOOSE_ONE -> "You Only Get to Choose One";
            case BEGINNERS_BONUS -> "Beginner's Bonus";
            case ITS_SHINING_EXTRA_BRIGHT -> "It's Shining Extra Bright";
            default -> {
                StringBuilder title = new StringBuilder();
                for (String word : rule.name().toLowerCase(Locale.ROOT).split("_")) {
                    if (!title.isEmpty()) title.append(' ');
                    title.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
                }
                yield title.toString();
            }
        };
    }

    public String getDescription() {
        return switch (rule) {
            case A_GOOD_START -> "Use your rat stone normally, or give up 1 to 3 rat tails for that many rubies.";
            case AN_OPPORTUNISTIC_MOMENT -> "Draw 4 chips. If you have a ruby, you may exchange one drawn chip for the next value of the same color. If no trade is possible, take a green 1-chip. Return the other draws.";
            case RAT_INFESTATION -> "Double everyone's rat tails this round.";
            case CHOOSE_WISELY -> "Move your droplet 2 spaces or take a purple chip.";
            case YOU_ONLY_GET_TO_CHOOSE_ONE -> "Take a black chip, any available 2-chip, or 3 rubies.";
            case ROLL_THE_DIE -> "Everyone rolls the bonus die once and receives its reward.";
            case BEGINNERS_BONUS -> "Each player tied for the fewest victory points receives a green 1-chip.";
            case RATS_ARE_YOUR_FRIENDS -> "Take any available 4-chip or gain 1 victory point per rat tail you receive.";
            case WHEEL_AND_DEAL -> "You may trade 1 ruby for a 1-chip other than purple or black.";
            case LESS_IS_MORE -> "Everyone draws 5 chips. Each player with the lowest sum gets a blue 2-chip. Everyone else gets 1 ruby. Return the draws.";
            case JUST_IN_TIME -> "Gain 4 victory points or remove a white 1-chip from your bag.";
            case THE_POT_IS_FILLING_UP -> "Everyone moves their droplet 1 space forward.";
            case CHARITY -> "Each player tied for the fewest rubies receives 1 ruby.";
            case THE_POT_IS_FULL -> "Each player who qualifies for the bonus die rolls twice.";
            case WELL_STIRRED -> "You may return the first white chip you draw this round.";
            case LIVING_IN_LUXURY -> "Your pot can hold up to 9 in white-chip value this round.";
            case A_SECOND_CHANCE -> "After placing your fifth chip, you may restart your potion once this round.";
            case STRONG_INGREDIENT -> "After stopping safely, draw up to 5 chips and optionally place one. Start with this round's starting player.";
            case SEASONED_PERFECTLY -> "If your white chips total exactly 7 at the end of brewing, move your droplet 1 space.";
            case SCHADENFREUDE -> "If your pot explodes, the player to your left receives one 2-chip.";
            case ITS_SHINING_EXTRA_BRIGHT -> "A scoring space with a ruby awards one extra ruby.";
            case LUCKY_DEVIL -> "A scoring space with a ruby awards 2 extra victory points, even after an explosion.";
            case PUMPKIN_PATCH_PARTY -> "Each orange chip moves 1 extra space this round.";
            case MAGIC_POTION -> "All flasks refill for free at the end of the round.";
        };
    }

    @Override
    public String toString() {
        return getTitle() + " - " + getDescription();
    }
}