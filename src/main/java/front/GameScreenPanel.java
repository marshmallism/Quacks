package front;
import back.*;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.text.AttributedString;
import java.util.*;
import java.util.List;
import static front.QuacksRunner.*;

public class GameScreenPanel extends JPanel implements MouseListener, MouseMotionListener, KeyListener {
    // the art is all 1920x1080 so i draw and click everything in those numbers
    // and then just scale it to whatever size the window is
    private static final int ART_WIDTH = 1920;
    private static final int ART_HEIGHT = 1080;

    // center of each space on the cauldron (0-53), i measured these off Cauldron.png (771x467)
    private static final int[][] SPACES = {
            {349, 155}, {392, 163}, {422, 140}, {397, 110}, {354, 105}, {310, 118}, {280, 145}, {292, 180}, {327, 205}, {370, 210},
            {422, 198}, {462, 178}, {475, 144}, {465, 112}, {435, 84}, {392, 75}, {347, 69}, {305, 75}, {262, 90}, {235, 118},
            {225, 155}, {237, 193}, {267, 220}, {305, 245}, {357, 252}, {410, 252}, {457, 235}, {495, 210}, {522, 170}, {530, 134},
            {522, 99}, {492, 75}, {462, 55}, {415, 38}, {372, 35}, {325, 35}, {280, 45}, {242, 60}, {207, 78}, {180, 108},
            {172, 145}, {165, 180}, {175, 217}, {212, 248}, {252, 274}, {302, 288}, {355, 294}, {410, 293}, {462, 282}, {512, 262},
            {550, 234}, {567, 202}, {572, 155}, {563, 105}};

    //where everyone sits
    // p1 top left (red), p2 top right (yellow), p3 bottom left (blue), p4 bottom right (green)
    private static final int CAULDRON_W = 512;
    private static final int CAULDRON_H = 340;
    private static final int[] SLOT_X = {46, 1334, 73, 1348};      // cauldron x
    private static final int[] SLOT_Y = {191, 198, 617, 617};      // cauldron y
    private static final int[] BAG_X = {560, 1213, 583, 1231};
    private static final int[] BAG_Y = {413, 420, 840, 844};
    private static final int[] STATS_X = {252, 1540, 279, 1554};   // centers beneath the cauldrons
    private static final int[] STATS_Y = {572, 578, 994, 994};     // baselines for the first stats row
    private static final String[] COLORS = {"red", "gold", "blue", "green"};
    private static final String[] DIE_REWARD_LABELS = {"+2 VP", "MOVE +1", "+1 PUMPKIN", "+1 RUBY", "+1 VP"};
    // each player gets a draw key and a stop key
    private static final int[] DRAW_KEYS = {KeyEvent.VK_Q, KeyEvent.VK_P, KeyEvent.VK_Z, KeyEvent.VK_N};
    private static final int[] STOP_KEYS = {KeyEvent.VK_A, KeyEvent.VK_L, KeyEvent.VK_X, KeyEvent.VK_M};

    // boxes you can click (x, y, width, height)
    Rectangle instruction = new Rectangle(658, 20, 281, 100);
    Rectangle scoreboard = new Rectangle(990, 20, 281, 100);
    Rectangle fortune = new Rectangle(807, 778, 116, 191);       // the deck, face down
    Rectangle shownCard = new Rectangle(1000, 781, 132, 188);    // the spot where the card shows up
    Rectangle scroll = new Rectangle(840, 962, 281, 118);        // the scroll under the cards
    private final Rectangle fortuneDescription = new Rectangle(715, 634, 490, 135);
    Rectangle[] options = new Rectangle[16];

    // books in the middle, left column first then right column
    private static final ChipColor[] BOOK_COLORS = {
            ChipColor.BLUE, ChipColor.RED, ChipColor.PURPLE, ChipColor.GREEN, ChipColor.YELLOW
    };
    Rectangle[] bookBox = {
            new Rectangle(719, 156, 198, 127), new Rectangle(719, 313, 198, 127), new Rectangle(719, 471, 198, 127),
            new Rectangle(1002, 156, 191, 127), new Rectangle(1002, 307, 191, 127)};

    // these change with the number of players so setupBoxes() figures them out
    Rectangle[] cauldronBox, bagBox, drawBox, stopBox, flaskBox;
    int[] statsX, statsY;

    public QuacksGame g;
    BufferedImage[] diceImages;
    BufferedImage bg;
    BufferedImage[] gameImages;
    BufferedImage fortuneBack, scrollImage, emptyFlask, instructionScoreboardPlank;
    BufferedImage[] droplets = new BufferedImage[4];
    private final BufferedImage[] ratStones = new BufferedImage[4];
    ArrayList<BufferedImage> books = new ArrayList<>();
    HashMap<String, BufferedImage> chipImages = new HashMap<>();
    // which gameImages spot has each players flask (red, yellow, blue, green)
    int[] flaskIndex = {4, 6, 1, 3};
    // One typography style is used for every label, phase title, prompt, and button.
    private static final Font UI_FONT = new Font("Georgia", Font.BOLD, 20);
    int numPlayers;

    private int evalPlayer = 0;
    private int[] playerCoins;
    private int[] buysMade;
    private HashSet<ChipColor>[] boughtColors;
    private Rectangle[] buyBox;
    private Rectangle[] buyYesBox;
    private Rectangle[] coinBox;
    private Rectangle[] flaskYesBox;
    private Rectangle[] flaskNoBox;
    private Rectangle[] dropletSpendBox;
    private Rectangle[] flaskSpendBox;
    private Rectangle[] skipRubyBox;
    private Rectangle[] keepVPBox;
    private Rectangle[] keepCoinsBox;
    private Rectangle[] valueBoxes = new Rectangle[3];
    private Rectangle[] tierBoxes = new Rectangle[3];
    private Chip pendingChip;
    private int pendingChipPlayer = -1;
    private int hoveredBag = -1;
    private ChipColor selectedColor;
    private IngredientBook selectedBook;
    private int selectedBookIndex = -1;
    private String screenPrompt = "";
    private boolean waitingForFlask = false;
    private boolean waitingForExplosionChoice = false;
    private boolean waitingForPurchase = false;
    private boolean buyingFinished = false;
    private boolean evaluationReadyForBuying = false;
    private boolean shopOpened = false;
    private final Rectangle goToShopButton = new Rectangle(730, 520, 460, 112);
    private final Rectangle rubyContinueButton = new Rectangle(760, 520, 400, 112);
    private boolean[] buyingDone;
    private final int[] rubiesEarned;
    private final List<List<CauldronEffect>> fortuneEffects = new ArrayList<>();
    private boolean[] refillDone;
    private boolean waitingForRefill = false;
    private int activeBuyer = -1;
    private int[] bonusDieRolls;
    private int[] dieRolls;
    private boolean bonusDieTie;
    private boolean resolvingFortune;
    private FortunePrompt fortunePrompt;
    private int selectedFortuneOption;
    private boolean[] evaluated;

    private record FortunePrompt(int playerIndex, String message, List<String> options, SecondaryLoop inputLoop) {
        private static final int ROW_HEIGHT = 48;

        Rectangle bounds() {
            int height = 120 + ROW_HEIGHT * options.size();
            return new Rectangle(715, 620 - height, 490, height);
        }

        Rectangle optionBounds(int index) {
            Rectangle area = bounds();
            return new Rectangle(area.x + 18, area.y + 108 + ROW_HEIGHT * index, area.width - 36, 40);
        }
    }

    private record CauldronEffect(BufferedImage icon, String label) {}

    private record FortuneState(List<Chip> chips, int victoryPoints, int rubies, int droplet, PlacedChip lastPlaced) {
        static FortuneState of(Player player) {
            List<Chip> chips = new ArrayList<>(player.getBag().getAvailableChips());
            chips.addAll(player.getBag().getDrawnChips());
            List<PlacedChip> placed = player.getPot().getPlacedChips();
            return new FortuneState(chips, player.getTotalScore() + player.getCurrentScore(),
                    player.getRubies(), player.getDropletPos(), placed.isEmpty() ? null : placed.getLast());
        }
    }

    public GameScreenPanel(int numPlayers, int set) throws IOException {
        this.numPlayers = numPlayers;
        g = new QuacksGame(numPlayers, set);
        playerCoins = new int[numPlayers];
        buysMade = new int[numPlayers];
        boughtColors = new HashSet[numPlayers];
        dieRolls = new int[numPlayers];
        Arrays.fill(dieRolls, -1);
        evaluated = new boolean[numPlayers];
        buyingDone = new boolean[numPlayers];
        rubiesEarned = new int[numPlayers];
        refillDone = new boolean[numPlayers];
        bonusDieRolls = new int[numPlayers];
        Arrays.fill(bonusDieRolls, -1);
        for (int i = 0; i < numPlayers; i++) {
            boughtColors[i] = new HashSet<>();
            fortuneEffects.add(new ArrayList<>());
        }
        buyBox = new Rectangle[numPlayers];
        buyYesBox = new Rectangle[numPlayers];
        coinBox = new Rectangle[numPlayers];
        flaskYesBox = new Rectangle[numPlayers];
        flaskNoBox = new Rectangle[numPlayers];
        dropletSpendBox = new Rectangle[numPlayers];
        flaskSpendBox = new Rectangle[numPlayers];
        skipRubyBox = new Rectangle[numPlayers];
        keepVPBox = new Rectangle[numPlayers];
        keepCoinsBox = new Rectangle[numPlayers];
        diceImages = new BufferedImage[5];
        gameImages = new BufferedImage[8];
        try {
            diceImages[0] = ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/Dice/2VPDice.png")));
            diceImages[1] = ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/Dice/DropletForwardDice.png")));
            diceImages[2] = ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/Dice/PumpkinDice.png")));
            diceImages[3] = ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/Dice/RubyDice.png")));
            diceImages[4] = ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/Dice/VictoryPointDice.png")));
            bg = ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/Background/GameScreen.png")));
            instructionScoreboardPlank = ImageIO.read(Objects.requireNonNull(
                    GameScreenPanel.class.getResource("/Background/Instruction_Scoreboard_Plank.png")));
            gameImages[0] = ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/FlaskBagRubyExplosion/Bag.png")));
            gameImages[1] = ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/FlaskBagRubyExplosion/BlueFlask.png")));
            gameImages[2] = ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/FlaskBagRubyExplosion/Explosion.png")));
            gameImages[3] = ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/FlaskBagRubyExplosion/GreenFlask.png")));
            gameImages[4] = ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/FlaskBagRubyExplosion/RedFlask.png")));
            gameImages[5] = ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/FlaskBagRubyExplosion/Ruby.png")));
            gameImages[6] = ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/FlaskBagRubyExplosion/YellowFlask.png")));
            gameImages[7] = ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/The Boards/Cauldron.png")));
            fortuneBack = ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/Fortune Cards/FBack.png")));
            scrollImage = ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/Background/Scroll.png")));
            for (int i = 0; i < 4; i++) {
                droplets[i] = trim(ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/The Circles/droplet_" + COLORS[i] + ".png"))));
                ratStones[i] = trim(ImageIO.read(Objects.requireNonNull(
                        GameScreenPanel.class.getResource("/The Circles/rat_stone_" + COLORS[i] + ".png"))));
            }

            // the pictures have blank see through edges so cut those off
            for (int i = 0; i < 7; i++) {
                gameImages[i] = trim(gameImages[i]);
            }
            for (int i = 0; i < diceImages.length; i++) {
                diceImages[i] = trim(diceImages[i]);
            }
            fortuneBack = trim(fortuneBack);
            try {
                emptyFlask = trim(ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/FlaskBagRubyExplosion/EmptyFlask.png"))));
            } catch (Exception e) {
                emptyFlask = gameImages[flaskIndex[0]];
            }

            books.add(readBook("blue_crowskull_set" + set));
            books.add(readBook("red_toadstool_set" + set));
            books.add(readBook("purple_ghostsbreath_set" + set));
            books.add(readBook("green_spider_set" + set));
            books.add(readBook("yellow_mandrake_set" + set));

        } catch (Exception e) {
            throw new IOException("Could not load the images for the game screen.", e);
        }
        this.addMouseListener(this);
        this.addMouseMotionListener(this);
        this.addKeyListener(this);
        setFocusable(true);
    }

    private BufferedImage readBook(String name) throws Exception {
        return trim(ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/Sets/book_" + name + ".png"))));
    }

    // cuts the blank edges off a picture
    private BufferedImage trim(BufferedImage img) {
        int minX = img.getWidth(), minY = img.getHeight(), maxX = -1, maxY = -1;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if ((img.getRGB(x, y) >>> 24) > 20) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        if (maxX < 0)
            return img;
        return img.getSubimage(minX, minY, maxX - minX + 1, maxY - minY + 1);
    }

    // gets the picture for a chip like Blue2.png (some colors dont have every number so it falls back to 1)
    private BufferedImage chipImage(Chip c) {
        String color = c.getColor().name().charAt(0) + c.getColor().name().substring(1).toLowerCase();
        String key = color + c.getValue();
        if (!chipImages.containsKey(key)) {
            BufferedImage img = null;
            String[] tries = {key, color + "1", color};
            for (int i = 0; i < tries.length && img == null; i++) {
                try {
                    img = trim(ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/Chips/" + tries[i] + ".png"))));
                } catch (Exception e) {
                    img = null;
                }
            }
            chipImages.put(key, img);
        }
        return chipImages.get(key);
    }

    // figures out where the cauldrons, bags and flasks go for this many players
    private void setupBoxes() {
        int n = g.getPlayers().size();
        cauldronBox = new Rectangle[n];
        bagBox = new Rectangle[n];
        drawBox = new Rectangle[n];
        stopBox = new Rectangle[n];
        flaskBox = new Rectangle[n];
        statsX = new int[n];
        statsY = new int[n];

        int move = n == 2 ? 200 : 0;
        int bw = 106;
        int bh = 121;
        for (int i = 0; i < n; i++) {
            cauldronBox[i] = new Rectangle(SLOT_X[i], SLOT_Y[i] + move, CAULDRON_W, CAULDRON_H);
            bagBox[i] = new Rectangle(BAG_X[i], BAG_Y[i] + move, bw, bh);
            drawBox[i] = new Rectangle(bagBox[i].x + 56 * bw / 368, bagBox[i].y + 206 * bh / 418, 250 * bw / 368, 78 * bh / 418);
            stopBox[i] = new Rectangle(bagBox[i].x + 56 * bw / 368, bagBox[i].y + 309 * bh / 418, 250 * bw / 368, 78 * bh / 418);
            BufferedImage flask = gameImages[flaskIndex[i]];
            int fh = 165;
            int fw = fh * flask.getWidth() / flask.getHeight();
            flaskBox[i] = new Rectangle(SLOT_X[i] + 418 - fw / 2, SLOT_Y[i] + move + 312 - fh, fw, fh);
            statsX[i] = STATS_X[i];
            statsY[i] = STATS_Y[i] + move;
            buyYesBox[i] = new Rectangle(bagBox[i].x + 5, bagBox[i].y + bh + 3, 62, 25);
            buyBox[i] = new Rectangle(bagBox[i].x + 5, bagBox[i].y + bh + 31, 62, 25);
            coinBox[i] = new Rectangle(bagBox[i].x + 70, bagBox[i].y + bh + 3, 27, 27);
            // leave a little room so the flask text ain't sitting on the pot
            int flaskChoiceY = flaskBox[i].y + flaskBox[i].height + 52;
            flaskYesBox[i] = new Rectangle(flaskBox[i].x + flaskBox[i].width / 2 - 50, flaskChoiceY, 48, 23);
            flaskNoBox[i] = new Rectangle(flaskBox[i].x + flaskBox[i].width / 2 + 2, flaskChoiceY, 48, 23);
            dropletSpendBox[i] = new Rectangle(flaskBox[i].x - 34, flaskBox[i].y + flaskBox[i].height + 22, 53, 23);
            flaskSpendBox[i] = new Rectangle(flaskBox[i].x + 21, flaskBox[i].y + flaskBox[i].height + 22, 53, 23);
            skipRubyBox[i] = new Rectangle(flaskBox[i].x + 76, flaskBox[i].y + flaskBox[i].height + 22, 48, 23);
            keepVPBox[i] = new Rectangle(cauldronBox[i].x + (i % 2 == 0 ? 435 : -105), cauldronBox[i].y + 35, 90, 27);
            keepCoinsBox[i] = new Rectangle(keepVPBox[i].x, keepVPBox[i].y + 31, 90, 27);
        }
    }

    // ---------------------------------------------------------------- drawing
    @Override
    public void paintComponent(Graphics gr) {
        Graphics2D g2 = (Graphics2D) gr;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.drawImage(bg, 0, 0, getWidth(), getHeight(), null);

        // from here on we draw in 1920x1080 and it gets scaled to the window
        g2.scale(getWidth() / (double) ART_WIDTH, getHeight() / (double) ART_HEIGHT);
        setupBoxes();

        drawTop(g2);
        drawBooks(g2);
        drawPlayers(g2);
        drawFortune(g2);
        drawBuyingButtons(g2);
        drawPhaseChoices(g2);
        drawShopPrompt(g2);
        drawRubyContinue(g2);
        if (g.getPhase() != QuacksGame.Phase.END && fortunePrompt == null) drawBagContents(g2);
        drawFortunePrompt(g2);
        if (g.getPhase() == QuacksGame.Phase.END) drawGameOver(g2);
    }

    // round box and the instruction/scoreboard image
    private void drawTop(Graphics2D g2) {
        int brewer = g.getFinalRoundBrewerIndex();
        int headerHeight = waitingForExplosionChoice || brewer >= 0 ? 115 : 88;
        g2.setPaint(new GradientPaint(0, 42, new Color(98, 54, 26), 0, 35 + headerHeight, new Color(66, 35, 15)));
        g2.fillRoundRect(35, 35, 490, headerHeight, 18, 18);
        g2.setPaint(null);
        g2.setStroke(new BasicStroke(2));
        g2.setColor(new Color(207, 168, 84));
        g2.drawRoundRect(35, 35, 490, headerHeight, 18, 18);
        g2.setStroke(new BasicStroke(1));
        drawText(g2, "ROUND " + Math.min(g.getRound(), 9) + " / 9", 280, 68, 420, 27, new Color(248, 228, 170));
        String phaseTitle;
        switch (g.getPhase()) {
            case FORTUNE -> phaseTitle = "FORTUNE CARD PHASE";
            case POTION -> phaseTitle = brewer < 0 ? "BREWING PHASE" : g.getPlayers().get(brewer).getName() + " - BREWING";
            case EVALUATION -> {
                if (waitingForExplosionChoice) phaseTitle = g.getPlayers().get(evalPlayer).getName() + " - EXPLOSION REWARD";
                else if (waitingForRefill) phaseTitle = "SPEND RUBIES";
                else if (evaluationReadyForBuying) phaseTitle = "BUYING PHASE";
                else phaseTitle = "EVALUATION: BONUS DIE / CHIP ACTIONS / RUBIES / VP";
            }
            case END -> phaseTitle = "GAME OVER";
            default -> phaseTitle = "";
        }
        drawText(g2, phaseTitle, 280, 101, 455, 20, new Color(255, 226, 164));
        if (waitingForExplosionChoice) {
            String vpKey = KeyEvent.getKeyText(DRAW_KEYS[evalPlayer]);
            String coinsKey = KeyEvent.getKeyText(STOP_KEYS[evalPlayer]);
            drawText(g2, vpKey + " = KEEP VP     " + coinsKey + " = KEEP COINS",
                    280, 132, 455, 23, new Color(255, 239, 203));
        } else if (brewer >= 0) {
            String drawKey = KeyEvent.getKeyText(DRAW_KEYS[brewer]);
            String stopKey = KeyEvent.getKeyText(STOP_KEYS[brewer]);
            String actions = waitingForFlask ? " = USE FLASK     " + stopKey + " = KEEP CHIP"
                    : " = DRAW     " + stopKey + " = STOP";
            drawText(g2, drawKey + actions, 280, 132, 455, 23, new Color(255, 239, 203));
        }
        if (bonusDieTie) {
            drawText(g2, "BONUS DIE TIE", 280, 149 + headerHeight - 88, 455, 20, new Color(55, 32, 14));
        }

        g2.drawImage(instructionScoreboardPlank, 590, 0, 757, 155, null);
        drawKeyboardGuide(g2);
    }

    private void drawKeyboardGuide(Graphics2D g2) {
        Rectangle guide = new Rectangle(1385, 35, 500, 138);
        Color ink = new Color(42, 23, 9);
        g2.setColor(new Color(249, 230, 191));
        g2.fillRoundRect(guide.x, guide.y, guide.width, guide.height, 18, 18);
        g2.setColor(new Color(116, 73, 35));
        g2.drawRoundRect(guide.x, guide.y, guide.width, guide.height, 18, 18);
        int center = guide.x + guide.width / 2;
        drawText(g2, "KEYBOARD  /  DRAW - STOP", center, guide.y + 28, 450, 22, ink);

        // use the same keys as the input code so the reminder don't get out of sync
        for (int i = 0; i < g.getPlayers().size(); i++) {
            String draw = KeyEvent.getKeyText(DRAW_KEYS[i]);
            String stop = KeyEvent.getKeyText(STOP_KEYS[i]);
            String keys = g.getPlayers().get(i).getName() + "   " + draw + " / " + stop;
            int x = center - 120 + (i % 2) * 240;
            int y = guide.y + 59 + (i / 2) * 29;
            drawText(g2, keys, x, y, 218, 23, ink);
        }

        drawText(g2, "ENTER: FORTUNE     1-9: NUMBERED CHOICES",
                center, guide.y + 121, 452, 19, ink);
    }

    private void drawBooks(Graphics2D g2) {
        for (int i = 0; i < books.size(); i++) {
            if (g.isIngredientUnlocked(BOOK_COLORS[i])) {
                drawFit(g2, books.get(i), bookBox[i]);
            }
        }
    }

    public void drawPlayers(Graphics2D g2) {
        ArrayList<Player> players = g.getPlayers();
        int brewer = g.getFinalRoundBrewerIndex();
        for (int i = 0; i < players.size(); i++) {
            // just the one pot on screen while somebody's brewing in round nine
            if (brewer >= 0 && i != brewer) continue;
            Player p = players.get(i);
            Rectangle c = cauldronBox[i];
            g2.drawImage(gameImages[7], c.x, c.y, c.width, c.height, null);
            drawActivePlayerHighlight(g2, i, c);

            int size = c.width * 65 / 1000;
            for (PlacedChip pc : p.getPot().getPlacedChips()) {
                int pos = Math.max(0, Math.min(53, pc.getPosition()));
                int x = c.x + SPACES[pos][0] * c.width / 771;
                int y = c.y + SPACES[pos][1] * c.height / 467;
                BufferedImage chip = chipImage(pc.getChip());
                if (chip != null)
                    g2.drawImage(chip, x - size / 2, y - size / 2, size, size, null);
            }

            if (g.getPhase() == QuacksGame.Phase.POTION && p.getRatTails() > 0) {
                int rat = p.getRatStonePos();
                int ratX = c.x + SPACES[rat][0] * c.width / 771 - size / 2;
                int ratY = c.y + SPACES[rat][1] * c.height / 467 - size / 2;
                g2.drawImage(ratStones[i], ratX, ratY, size, size, null);
            }

            int drop = Math.max(0, Math.min(53, p.getDropletPos()));
            int dropX = c.x + SPACES[drop][0] * c.width / 771 - size * 6 / 10;
            int dropY = c.y + SPACES[drop][1] * c.height / 467 - size * 6 / 10;
            // draw the droplet last so the chips dont cover its new position
            g2.drawImage(droplets[i], dropX, dropY, size * 12 / 10, size * 12 / 10, null);

            BufferedImage flask = p.isFlaskFull() ? gameImages[flaskIndex[i]] : emptyFlask;
            g2.drawImage(flask, flaskBox[i].x, flaskBox[i].y, flaskBox[i].width, flaskBox[i].height, null);
            g2.drawImage(gameImages[0], bagBox[i].x, bagBox[i].y, bagBox[i].width, bagBox[i].height, null);

            g2.setColor(new Color(35, 25, 15, 130));
            if (!canDraw(i))
                g2.fillRoundRect(drawBox[i].x, drawBox[i].y, drawBox[i].width, drawBox[i].height, 8, 8);
            if (!canStop(i))
                g2.fillRoundRect(stopBox[i].x, stopBox[i].y, stopBox[i].width, stopBox[i].height, 8, 8);

            if (g.getPhase() != QuacksGame.Phase.END && !waitingForExplosionChoice) {
                boolean answering = (waitingForFlask && pendingChipPlayer == i) || (waitingForRefill && !refillDone[i]);
                String hint = answering
                        ? KeyEvent.getKeyText(DRAW_KEYS[i]) + " = YES   " + KeyEvent.getKeyText(STOP_KEYS[i]) + " = NO"
                        : "HOVER TO VIEW BAG";
                drawText(g2, hint, bagBox[i].x + bagBox[i].width / 2,
                        bagBox[i].y + bagBox[i].height + 25, 150, 19, new Color(42, 23, 9));
            }

            int flaskLabelY = flaskBox[i].y + flaskBox[i].height + 42;
            if (!p.isFlaskFull() && !waitingForRefill)
                drawText(g2, "FLASK EMPTY", flaskBox[i].x + flaskBox[i].width / 2,
                        flaskLabelY, 128, 20, new Color(105, 35, 20));

            if (waitingForFlask && pendingChipPlayer == i) {
                drawText(g2, "USE FLASK?", flaskBox[i].x + flaskBox[i].width / 2,
                        flaskLabelY, 128, 20, new Color(45, 25, 10));
                drawSmallButton(g2, flaskYesBox[i], "YES", new Color(55, 86, 43));
                drawSmallButton(g2, flaskNoBox[i], "NO", new Color(95, 45, 30));
            }
            if (waitingForRefill && !refillDone[i]) {
                drawText(g2, "SPEND 2 RUBIES?", flaskBox[i].x + flaskBox[i].width / 2,
                        flaskBox[i].y + flaskBox[i].height + 18, 150, 16, new Color(45, 25, 10));
                if (p.getDropletPos() < 53)
                    drawSmallButton(g2, dropletSpendBox[i], "DROPLET", new Color(55, 86, 43));
                if (!p.isFlaskFull())
                    drawSmallButton(g2, flaskSpendBox[i], "FLASK", new Color(75, 85, 125));
                drawSmallButton(g2, skipRubyBox[i], "SKIP", new Color(95, 45, 30));
            }

            if (p.isExploded() || p.getPot().isExploded()) {
                // Keep the explosion visible without covering the chips or nearby players.
                BufferedImage boom = gameImages[2];
                if (boom != null) {
                    int maxW = c.width * 58 / 100;
                    int maxH = c.height * 54 / 100;
                    double scale = Math.min(maxW / (double) boom.getWidth(),
                            maxH / (double) boom.getHeight());
                    int ew = Math.max(1, (int) Math.round(boom.getWidth() * scale));
                    int eh = Math.max(1, (int) Math.round(boom.getHeight() * scale));
                    int boomX = c.x + (c.width - ew) / 2;
                    int boomY = c.y + (c.height - eh) / 2;
                    g2.drawImage(boom, boomX, boomY, ew, eh, null);
                }
            }

            drawCauldronEffects(g2, i, c);

            if (waitingForExplosionChoice && evalPlayer == i) {
                drawSmallButton(g2, keepVPBox[i], "KEEP VP", new Color(95, 50, 25));
                drawSmallButton(g2, keepCoinsBox[i], "KEEP COINS", new Color(95, 50, 25));
            }

            int coins = g.getPhase() == QuacksGame.Phase.EVALUATION ? playerCoins[i] : p.getPot().getCoins();
            String text = "COINS: " + coins + "   RUBIES: " + p.getRubies() + "   VP: " + (p.getTotalScore() + p.getCurrentScore());
            drawText(g2, text, statsX[i], statsY[i], 300, 26, new Color(20, 12, 5));
            // add up what the white chips say, counting the chips would be wrong here
            drawText(g2, "CHERRY BOMBS: " + p.getPot().getWhiteSum(), statsX[i], statsY[i] + 30,
                    300, 24, new Color(20, 12, 5));
        }
    }

    private void drawBagContents(Graphics2D g2) {
        // peek at the counts, the order stays hidden
        int brewer = g.getFinalRoundBrewerIndex();
        if (hoveredBag < 0 || (brewer >= 0 && brewer != hoveredBag)) return;
        Player player = g.getPlayers().get(hoveredBag);
        Map<ChipColor, TreeMap<Integer, Integer>> counts = player.getBag().getIngredientCounts();
        int groups = 0;
        for (var values : counts.values()) groups += values.size();

        int rows = Math.max(1, (groups + 3) / 4);
        Rectangle box = new Rectangle(700, 156, 520, 62 + rows * 44);
        Color ink = new Color(42, 23, 9);
        g2.setColor(new Color(249, 230, 191));
        g2.fillRoundRect(box.x, box.y, box.width, box.height, 18, 18);
        g2.setColor(new Color(116, 73, 35));
        g2.drawRoundRect(box.x, box.y, box.width, box.height, 18, 18);
        String title = player.getName() + "'s bag";
        drawText(g2, title, box.x + box.width / 2, box.y + 30, box.width - 24, 25, ink);
        int chips = player.getBagSize();
        String total = chips == 0 ? "Bag is empty" : chips + (chips == 1 ? " chip left" : " chips left");
        drawText(g2, total, box.x + box.width / 2, box.y + 53, box.width - 24, 19, ink);

        int slot = 0;
        for (var color : counts.entrySet()) {
            for (var value : color.getValue().entrySet()) {
                Chip chip = new Chip(color.getKey(), value.getKey());
                int x = box.x + 16 + (slot % 4) * 125;
                int y = box.y + 63 + (slot / 4) * 44;
                drawFit(g2, chipImage(chip), new Rectangle(x, y, 34, 34));
                drawText(g2, chip.toString(), x + 77, y + 13, 78, 15, ink);
                drawText(g2, "x" + value.getValue(), x + 77, y + 33, 78, 19, ink);
                slot++;
            }
        }
    }

    private void drawCauldronEffects(Graphics2D g2, int player, Rectangle cauldron) {
        int width = 120;
        int x = player % 2 == 0 ? cauldron.x + cauldron.width + 8 : cauldron.x - width - 8;
        int y = cauldron.y + 18;
        if (waitingForExplosionChoice && evalPlayer == player) {
            y = keepCoinsBox[player].y + keepCoinsBox[player].height + 6;
        }
        for (CauldronEffect effect : fortuneEffects.get(player)) {
            drawEffect(g2, x, y, width, effect.icon(), effect.label());
            y += 49;
        }
        for (int roll : new int[] {dieRolls[player], bonusDieRolls[player]}) {
            if (roll < 0) continue;
            drawEffect(g2, x, y, width, diceImages[roll], DIE_REWARD_LABELS[roll]);
            y += 49;
        }
        if (rubiesEarned[player] > 0) {
            drawEffect(g2, x, y, width, gameImages[5], rubyLabel(rubiesEarned[player]));
        }
    }

    private void drawEffect(Graphics2D g2, int x, int y, int width, BufferedImage icon, String label) {
        g2.setColor(new Color(250, 232, 190, 235));
        g2.fillRoundRect(x, y, width, 46, 10, 10);
        drawFit(g2, icon, new Rectangle(x + (width - 26) / 2, y + 2, 26, 26));
        drawText(g2, label, x + width / 2, y + 42, width - 10, 19, new Color(35, 22, 10));
    }

    private String rubyLabel(int change) {
        return signed(change) + (Math.abs(change) == 1 ? " RUBY" : " RUBIES");
    }

    private String signed(int change) {
        return change > 0 ? "+" + change : Integer.toString(change);
    }

    private void addFortuneEffect(int player, BufferedImage icon, String label) {
        fortuneEffects.get(player).add(new CauldronEffect(icon, label));
    }

    private List<FortuneState> snapshotFortuneState() {
        return g.getPlayers().stream().map(FortuneState::of).toList();
    }

    private void showFortuneChanges(List<FortuneState> before) {
        for (int i = 0; i < numPlayers; i++) {
            FortuneState old = before.get(i);
            FortuneState now = FortuneState.of(g.getPlayers().get(i));
            for (Chip chip : now.chips()) {
                if (!old.chips().contains(chip)) addFortuneEffect(i, chipImage(chip), "+1 " + ingredientName(chip));
            }
            for (Chip chip : old.chips()) {
                if (!now.chips().contains(chip)) addFortuneEffect(i, chipImage(chip), "-1 " + ingredientName(chip));
            }
            int rubyChange = now.rubies() - old.rubies();
            if (rubyChange != 0) addFortuneEffect(i, gameImages[5], rubyLabel(rubyChange));
            int vpChange = now.victoryPoints() - old.victoryPoints();
            if (vpChange != 0) addFortuneEffect(i, diceImages[4], signed(vpChange) + " VP");
            int dropletChange = now.droplet() - old.droplet();
            if (dropletChange != 0) addFortuneEffect(i, droplets[i], "MOVE " + signed(dropletChange));
            if (g.hasFortune(FortuneRule.STRONG_INGREDIENT) && now.lastPlaced() != null
                    && now.lastPlaced() != old.lastPlaced()) {
                Chip added = now.lastPlaced().getChip();
                addFortuneEffect(i, chipImage(added), "+1 " + ingredientName(added));
            }
        }
    }

    private String ingredientName(Chip chip) {
        return switch (chip.getColor()) {
            case WHITE -> "CHERRY BOMB";
            case ORANGE -> "PUMPKIN";
            case BLUE -> "CROW SKULL";
            case RED -> "TOADSTOOL";
            case YELLOW -> "MANDRAKE";
            case GREEN -> "SPIDER";
            case BLACK -> "HAWKMOTH";
            case PURPLE -> "GHOST BREATH";
        };
    }

    // Follow the board layout with the deck, the revealed card, and one phase action.
    private void drawFortune(Graphics2D g2) {
        drawFit(g2, fortuneBack, fortune);
        FortuneCard card = g.getCurrentFortune();
        g2.drawImage(scrollImage, scroll.x, scroll.y, scroll.width, scroll.height, null);
        Color ink = new Color(35, 22, 10);
        if (card == null) {
            drawText(g2, "REVEAL FORTUNE", 980, 1037, 190, 25, ink);
            return;
        }
        drawFit(g2, card.getImage(), shownCard);
        drawWrappedText(g2, card.getDescription(), fortuneDescription, ink);
        if (g.getPhase() == QuacksGame.Phase.FORTUNE) {
            drawText(g2, "START BREWING", 980, 1037, 190, 25, ink);
        }
    }

    private void drawWrappedText(Graphics2D g2, String message, Rectangle box, Color ink) {
        AttributedString text = new AttributedString(message);
        text.addAttribute(TextAttribute.FONT, UI_FONT.deriveFont(Font.PLAIN, 22f));
        LineBreakMeasurer lines = new LineBreakMeasurer(text.getIterator(), g2.getFontRenderContext());
        ArrayList<TextLayout> layouts = new ArrayList<>();
        float textHeight = 0;
        while (lines.getPosition() < message.length()) {
            TextLayout line = lines.nextLayout(box.width - 36);
            layouts.add(line);
            textHeight += line.getAscent() + line.getDescent() + line.getLeading();
        }

        g2.setColor(ink);
        float y = box.y + (box.height - textHeight) / 2;
        for (TextLayout line : layouts) {
            y += line.getAscent();
            line.draw(g2, box.x + (box.width - line.getAdvance()) / 2, y);
            y += line.getDescent() + line.getLeading();
        }
    }

    private void drawFortunePrompt(Graphics2D g2) {
        FortunePrompt prompt = fortunePrompt;
        if (prompt == null) return;

        Rectangle area = prompt.bounds();
        Color ink = new Color(35, 22, 10);
        g2.setColor(new Color(249, 230, 191));
        g2.fillRoundRect(area.x, area.y, area.width, area.height, 20, 20);
        g2.setColor(new Color(116, 73, 35));
        g2.drawRoundRect(area.x, area.y, area.width, area.height, 20, 20);
        drawText(g2, g.getPlayers().get(prompt.playerIndex()).getName(),
                area.x + area.width / 2, area.y + 36, area.width - 36, 26, ink);
        drawWrappedText(g2, prompt.message(), new Rectangle(area.x, area.y + 44, area.width, 56), ink);

        for (int i = 0; i < prompt.options().size(); i++) {
            Rectangle option = prompt.optionBounds(i);
            g2.setColor(new Color(94, 53, 28));
            g2.fillRoundRect(option.x, option.y, option.width, option.height, 10, 10);
            drawText(g2, (i + 1) + ". " + prompt.options().get(i), option.x + option.width / 2,
                    option.y + 28, option.width - 22, 22, new Color(255, 246, 222));
        }
    }

    private void advanceFortune() {
        if (resolvingFortune || g.getPhase() != QuacksGame.Phase.FORTUNE) return;
        if (g.getCurrentFortune() == null) {
            g.drawFortune();
        } else {
            resolvingFortune = true;
            try {
                List<FortuneState> before = snapshotFortuneState();
                g.startBrewing(this::chooseFortuneOption, (index, result) -> dieRolls[index] = result);
                if (!g.hasFortune(FortuneRule.ROLL_THE_DIE)) showFortuneChanges(before);
                for (int i = 0; i < numPlayers; i++) {
                    Player player = g.getPlayers().get(i);
                    if (g.hasFortune(FortuneRule.RAT_INFESTATION) && player.getRatTails() > 0) {
                        addFortuneEffect(i, ratStones[i], "+" + player.getRatTails() / 2 + " RAT TAILS");
                    } else if (g.hasFortune(FortuneRule.LIVING_IN_LUXURY)) {
                        addFortuneEffect(i, chipImage(new Chip(ChipColor.WHITE, 1)), "+2 WHITE LIMIT");
                    } else if (g.hasFortune(FortuneRule.PUMPKIN_PATCH_PARTY)) {
                        addFortuneEffect(i, chipImage(new Chip(ChipColor.ORANGE, 1)), "PUMPKIN MOVE +1");
                    }
                }
            } finally {
                resolvingFortune = false;
            }
        }
        repaint();
        requestFocusInWindow();
    }

    private int chooseFortuneOption(Player player, String message, List<String> options) {
        SecondaryLoop inputLoop = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
        fortunePrompt = new FortunePrompt(g.getPlayers().indexOf(player), message, options, inputLoop);
        selectedFortuneOption = -1;
        repaint();
        try {
            // Keep Swing painting and handling the on-board choices while the rule waits for a selection.
            inputLoop.enter();
            return selectedFortuneOption;
        } finally {
            fortunePrompt = null;
            repaint();
        }
    }

    private void selectFortuneOption(int option) {
        if (option < 0 || option >= fortunePrompt.options().size() || selectedFortuneOption >= 0) return;
        selectedFortuneOption = option;
        fortunePrompt.inputLoop().exit();
    }

    // ---- little drawing helpers
    // writes text centered on x, bottom at y, squished or stretched to fit the width
    private void drawText(Graphics2D g2, String text, int x, int y, int width, int size, Color color) {
        Font f = UI_FONT.deriveFont((float) size);
        FontMetrics metrics = g2.getFontMetrics(f);
        int measuredWidth = Math.max(1, metrics.stringWidth(text));
        double sx = Math.min(1.0, (double) width / measuredWidth);
        Font fitted = f.deriveFont(java.awt.geom.AffineTransform.getScaleInstance(sx, 1.0));
        g2.setFont(fitted);
        g2.setColor(color);
        FontMetrics fittedMetrics = g2.getFontMetrics();
        g2.drawString(text, x - fittedMetrics.stringWidth(text) / 2, y);
    }

    // draws a picture inside a box without stretching it weird
    private void drawFit(Graphics2D g2, BufferedImage img, Rectangle box) {
        if (img == null)
            return;
        int w = box.width;
        int h = w * img.getHeight() / img.getWidth();
        if (h > box.height) {
            h = box.height;
            w = h * img.getWidth() / img.getHeight();
        }
        g2.drawImage(img, box.x + (box.width - w) / 2, box.y + (box.height - h) / 2, w, h, null);
    }

    // ---------------------------------------------------------------- what you can do right now
    private boolean roundRunning() {
        return g.getPhase() == QuacksGame.Phase.POTION && !resolvingFortune && !waitingForFlask;
    }
    private boolean canDraw(int index) {
        return canStop(index) && g.getPlayers().get(index).getBagSize() > 0;
    }
    private boolean canStop(int index) {
        if (!roundRunning() || g.isFinishedBrewing(g.getPlayers().get(index))) return false;
        return g.getRound() != 9 || g.getFinalRoundBrewerIndex() == index;
    }

    // ---------------------------------------------------------------- game actions
    // pulls the next chip out of the bag and puts it in the cauldron
    private void drawChip(int index) {
        if (!canDraw(index)) return;
        Player p = g.getPlayers().get(index);
        Chip c = p.getBag().draw();
        if (c == null)
            return;

        resolvingFortune = true;
        try {
            if (g.returnFirstWhiteChip(index, c, this::chooseFortuneOption)) {
                addFortuneEffect(index, chipImage(c), "CHIP RETURNED");
                return;
            }
        } finally {
            resolvingFortune = false;
        }
        if (c.getColor() == ChipColor.WHITE && p.isFlaskFull()
                && p.getPot().getWhiteSum() + c.getValue() <= g.explosionThreshold(p)) {
            pendingChip = c;
            pendingChipPlayer = index;
            waitingForFlask = true;
            return;
        }

        placeDrawnChip(index, c);
    }

    private void placeDrawnChip(int index, Chip chip) {
        resolvingFortune = true;
        try {
            g.handleDraw(index, chip, this::chooseFortuneOption);
            if (g.hasFortune(FortuneRule.A_SECOND_CHANCE) && g.getPlayers().get(index).getPot().getPlacedChips().isEmpty()) {
                addFortuneEffect(index, gameImages[0], "POT RESTARTED");
            }
        } finally {
            resolvingFortune = false;
        }
        screenPrompt = g.getLastLog();
        checkAllDone();
    }

    private void stopPlayer(Player p) {
        p.stopDrawing();
        checkAllDone();
    }

    // if everyone stopped or blew up then brewing is done
    private void checkAllDone() {
        if (g.getPhase() == QuacksGame.Phase.POTION && g.allPlayersDone())
            beginEvaluation();
    }

    private void drawBuyingButtons(Graphics2D g2) {
        if (g.getPhase() != QuacksGame.Phase.EVALUATION || !waitingForPurchase || buyingFinished)
            return;
        for (int i = 0; i < numPlayers; i++) {
            if (buyingDone[i])
                continue;
            drawSmallButton(g2, buyYesBox[i], "YES", new Color(55, 86, 43));
            drawSmallButton(g2, buyBox[i], "BUY", new Color(95, 50, 25));
            g2.setColor(playerColor(i));
            g2.fillOval(coinBox[i].x, coinBox[i].y, coinBox[i].width, coinBox[i].height);
            g2.setColor(new Color(70, 45, 20));
            g2.drawOval(coinBox[i].x, coinBox[i].y, coinBox[i].width, coinBox[i].height);
            drawText(g2, "" + playerCoins[i], coinBox[i].x + coinBox[i].width / 2,
                    coinBox[i].y + 20, 24, 16, Color.BLACK);
        }
    }

    private void drawShopPrompt(Graphics2D g2) {
        if (!evaluationReadyForBuying || shopOpened || waitingForExplosionChoice) return;

        Rectangle b = goToShopButton;
        int scoringHeight = 64;
        int scoringY = b.y - scoringHeight - 12;
        g2.setColor(new Color(249, 230, 191));
        g2.fillRoundRect(b.x, scoringY, b.width, scoringHeight, 16, 16);
        g2.setColor(new Color(116, 73, 35));
        g2.drawRoundRect(b.x, scoringY, b.width, scoringHeight, 16, 16);
        drawText(g2, "SCORING COMPLETE!", b.x + b.width / 2, scoringY + 43,
                b.width - 32, 34, new Color(35, 22, 10));

        // A substantial walnut-and-brass plaque: it reads as part of the board,
        // not as a generic Swing button or an oversized scroll graphic.
        g2.setColor(new Color(20, 12, 6, 105));
        g2.fillRoundRect(b.x + 5, b.y + 7, b.width, b.height, 24, 24);
        g2.setPaint(new GradientPaint(b.x, b.y, new Color(151, 101, 49),
                b.x, b.y + b.height, new Color(75, 39, 17)));
        g2.fillRoundRect(b.x, b.y, b.width, b.height, 24, 24);
        g2.setPaint(null);
        g2.setStroke(new BasicStroke(4f));
        g2.setColor(new Color(225, 184, 105));
        g2.drawRoundRect(b.x + 2, b.y + 2, b.width - 4, b.height - 4, 21, 21);
        g2.setStroke(new BasicStroke(1.5f));
        g2.setColor(new Color(255, 231, 179, 150));
        g2.drawRoundRect(b.x + 9, b.y + 9, b.width - 18, b.height - 18, 16, 16);
        g2.setStroke(new BasicStroke(1f));

        // Small ornamental divider and clear two-line call to action.
        g2.setColor(new Color(226, 187, 119, 190));
        g2.fillOval(b.x + 29, b.y + 39, 9, 9);
        g2.fillOval(b.x + b.width - 38, b.y + 39, 9, 9);
        drawText(g2, "ENTER THE SHOP", b.x + b.width / 2, b.y + 53,
                b.width - 75, 28, new Color(255, 239, 203));
        drawText(g2, "PURCHASE INGREDIENTS", b.x + b.width / 2, b.y + 81,
                b.width - 90, 14, new Color(239, 211, 161));
    }

    // A soft player-colour wash identifies whose choice is on the board.
    private void drawActivePlayerHighlight(Graphics2D g2, int playerIndex, Rectangle cauldron) {
        boolean active = fortunePrompt != null
                ? fortunePrompt.playerIndex() == playerIndex
                : g.getPhase() == QuacksGame.Phase.EVALUATION && ((waitingForExplosionChoice && evalPlayer == playerIndex)
                        || (waitingForRefill && !refillDone[playerIndex]));
        if (!active) return;

        Composite oldComposite = g2.getComposite();
        Color oldColor = g2.getColor();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.25f));
        g2.setColor(playerColor(playerIndex));
        g2.fillRoundRect(cauldron.x, cauldron.y, cauldron.width, cauldron.height, 20, 20);
        g2.setComposite(oldComposite);
        g2.setColor(oldColor);
    }

    // If nobody has at least two rubies, still show the final evaluation phase
    // and let the user explicitly continue instead of silently skipping it.
    private void drawRubyContinue(Graphics2D g2) {
        if (!waitingForRefill || !allRefillDone()) return;
        drawText(g2, "SPEND RUBIES", 960, 485, 650, 34, new Color(255, 230, 180));
        if (scrollImage != null)
            g2.drawImage(scrollImage, rubyContinueButton.x, rubyContinueButton.y,
                    rubyContinueButton.width, rubyContinueButton.height, null);
        drawText(g2, "CONTINUE TO NEXT ROUND", rubyContinueButton.x + rubyContinueButton.width / 2,
                rubyContinueButton.y + 68, rubyContinueButton.width - 35, 21, new Color(75, 42, 20));
    }

    private void openShop() {
        if (shopOpened || !evaluationReadyForBuying) return;
        shopOpened = true;
        repaint();

        QuacksRunner.showShop(
                g,
                player -> {
                    int index = g.getPlayers().indexOf(player);
                    return index < 0 ? 0 : playerCoins[index];
                },
                (player, color, value) -> {
                    int index = g.getPlayers().indexOf(player);
                    if (index < 0) return false;
                    int cost = g.getSupply().getCost(color, value);
                    if (cost < 0 || cost > playerCoins[index]) return false;
                    Chip chip = g.getSupply().takeIngredient(color, value);
                    if (chip == null) return false;
                    player.addChipToBag(chip);
                    playerCoins[index] -= cost;
                    return true;
                },
                this::completeShopping
        );
    }

    // Called by QuacksRunner only after every player has finished in ShopPanel.
    // Shopping is followed by the final evaluation step: spending rubies.
    private void completeShopping() {
        buyingFinished = true;
        evaluationReadyForBuying = false;
        waitingForPurchase = false;
        shopOpened = false;
        startFlaskRefill();
        repaint();
    }

    private void drawPhaseChoices(Graphics2D g2) {
        if (!waitingForPurchase || activeBuyer < 0 || selectedBook == null)
            return;

        if (selectedBookIndex < 0 || selectedBookIndex >= bookBox.length)
            return;
        Rectangle book = bookBox[selectedBookIndex];
        drawText(g2, "CHOOSE A CHIP", book.x + book.width / 2, book.y - 8,
                book.width, 17, new Color(55, 32, 14));
        for (int i = 0; i < tierBoxes.length; i++) {
            Rectangle b = tierBoxes[i];
            if (b == null)
                continue;
            int value = selectedColor == ChipColor.ORANGE || selectedColor == ChipColor.BLACK
                    ? 1 : (i == 0 ? 1 : i == 1 ? 2 : 4);
            int cost = selectedBook.getCost(i);
            boolean canAfford = cost <= playerCoins[activeBuyer];
            Color shade = canAfford ? new Color(67, 42, 20, 225) : new Color(95, 95, 95, 210);
            g2.setColor(shade);
            g2.fillRoundRect(b.x, b.y, b.width, b.height, 8, 8);
            g2.setColor(new Color(225, 190, 125));
            g2.setStroke(new BasicStroke(2));
            g2.drawRoundRect(b.x, b.y, b.width, b.height, 8, 8);
            g2.setStroke(new BasicStroke(1));
            drawText(g2, "VALUE " + value, b.x + b.width / 2, b.y + b.height / 2 - 3,
                    b.width - 5, 13, new Color(255, 235, 190));
            drawText(g2, cost + " COINS", b.x + b.width / 2, b.y + b.height / 2 + 15,
                    b.width - 5, 12, canAfford ? Color.WHITE : new Color(220, 170, 160));
        }
    }

    private boolean allRefillDone() {
        for (boolean done : refillDone)
            if (!done) return false;
        return true;
    }

    private void drawPanel(Graphics2D g2, String title, String message) {
        g2.setColor(new Color(34, 20, 10, 205));
        g2.fillRoundRect(570, 330, 780, 330, 28, 28);
        g2.setColor(new Color(224, 190, 125));
        g2.setStroke(new BasicStroke(4));
        g2.drawRoundRect(570, 330, 780, 330, 28, 28);
        g2.setStroke(new BasicStroke(1));
        drawText(g2, title, 960, 405, 680, 43, new Color(255, 226, 164));
        drawText(g2, message, 960, 475, 700, 25, new Color(255, 245, 220));
    }

    private void drawGameOver(Graphics2D g2) {
        List<Player> winners = g.getWinners();
        Player winner = winners.getFirst();
        int points = winner.getTotalScore() + winner.getCurrentScore();
        if (winners.size() == 1) {
            drawPanel(g2, winner.getName() + " wins!", points + " VP");
        } else {
            StringJoiner names = new StringJoiner(", ");
            for (Player player : winners) names.add(player.getName());
            drawPanel(g2, "Tied winners", names + " with " + points + " VP each");
        }
    }

    private void drawChoice(Graphics2D g2, Rectangle b, String text, Color accent) {
        // Larger parchment-and-walnut button, matching the game's wooden board.
        g2.setColor(new Color(35, 18, 8, 85));
        g2.fillRoundRect(b.x + 3, b.y + 5, b.width, b.height, 18, 18);
        Color warm = blend(new Color(112, 66, 31), accent, 0.24f);
        Color dark = blend(new Color(67, 36, 17), accent, 0.18f);
        g2.setPaint(new GradientPaint(b.x, b.y, warm.brighter(), b.x, b.y + b.height, dark));
        g2.fillRoundRect(b.x, b.y, b.width, b.height, 18, 18);
        g2.setPaint(null);
        g2.setColor(new Color(239, 207, 145));
        g2.setStroke(new BasicStroke(3f));
        g2.drawRoundRect(b.x + 1, b.y + 1, b.width - 2, b.height - 2, 18, 18);
        g2.setColor(new Color(255, 239, 199, 105));
        g2.drawRoundRect(b.x + 5, b.y + 5, b.width - 10, b.height - 10, 13, 13);
        g2.setStroke(new BasicStroke(1f));
        drawText(g2, text, b.x + b.width / 2, b.y + b.height / 2 + 8,
                b.width - 18, 20, new Color(255, 242, 211));
    }

    private Color playerColor(int i) {
        Color[] colors = {new Color(205, 55, 45), new Color(238, 177, 35),
                new Color(55, 105, 190), new Color(45, 160, 85)};
        return colors[i % colors.length];
    }

    private void drawSmallButton(Graphics2D g2, Rectangle b, String text, Color accent) {
        if (b == null || b.width <= 0 || b.height <= 0) return;
        int arc = Math.min(11, Math.max(6, b.height / 2));

        // Soft shadow gives the control a raised, physical-board feel.
        g2.setColor(new Color(20, 10, 4, 125));
        g2.fillRoundRect(b.x + 2, b.y + 3, b.width, b.height, arc, arc);

        // Warm wood base with only a restrained tint from the action color.
        Color top = blend(new Color(174, 119, 61), accent, 0.28f);
        Color bottom = blend(new Color(65, 34, 16), accent, 0.24f);
        g2.setPaint(new GradientPaint(b.x, b.y, top, b.x, b.y + b.height, bottom));
        g2.fillRoundRect(b.x, b.y, b.width, b.height, arc, arc);
        g2.setPaint(null);

        g2.setColor(new Color(255, 224, 158));
        g2.setStroke(new BasicStroke(2.4f));
        g2.drawRoundRect(b.x, b.y, b.width - 1, b.height - 1, arc, arc);
        g2.setColor(new Color(255, 248, 224, 175));
        g2.drawLine(b.x + 5, b.y + 3, b.x + b.width - 6, b.y + 3);
        g2.setStroke(new BasicStroke(1f));

        int textSize = b.height <= 24 ? 13 : b.height <= 30 ? 14 : 16;
        drawText(g2, text, b.x + b.width / 2, b.y + b.height / 2 + textSize / 3,
                b.width - 7, textSize, new Color(255, 250, 232));
    }

    private Color blend(Color base, Color tint, float amount) {
        float inverse = 1f - amount;
        return new Color(
                Math.min(255, Math.round(base.getRed() * inverse + tint.getRed() * amount)),
                Math.min(255, Math.round(base.getGreen() * inverse + tint.getGreen() * amount)),
                Math.min(255, Math.round(base.getBlue() * inverse + tint.getBlue() * amount)));
    }

    private int getTierCount(ChipColor color) {
        if (color == ChipColor.ORANGE || color == ChipColor.BLACK || color == ChipColor.PURPLE)
            return 1;
        return 3;
    }

    private String chipValueText(int index) {
        if (selectedBook == null || index >= getTierCount(selectedColor))
            return "";
        int value = selectedColor == ChipColor.ORANGE || selectedColor == ChipColor.BLACK
                || selectedColor == ChipColor.PURPLE ? 1 : (index == 0 ? 1 : index == 1 ? 2 : 4);
        return value + "  -  " + selectedBook.getCost(index) + " coins";
    }

    private int scoringCoins(Player p) {
        return p.getPot().getCoins();
    }

    private int scoringVP(Player p) {
        return p.getPot().getVPs();
    }

    private boolean scoringRuby(Player p) {
        return p.getPot().hasRuby();
    }

    private void beginEvaluation() {
        g.setPhase(QuacksGame.Phase.EVALUATION);
        buyingFinished = false;
        evaluationReadyForBuying = false;
        shopOpened = false;
        waitingForPurchase = false;
        waitingForExplosionChoice = false;
        waitingForRefill = false;
        activeBuyer = -1;
        Arrays.fill(dieRolls, -1);
        Arrays.fill(bonusDieRolls, -1);
        Arrays.fill(refillDone, false);
        Arrays.fill(rubiesEarned, 0);
        fortuneEffects.forEach(List::clear);
        for (int i = 0; i < numPlayers; i++) {
            playerCoins[i] = 0;
            buysMade[i] = 0;
            boughtColors[i].clear();
            evaluated[i] = false;
            buyingDone[i] = false;
        }

        resolvingFortune = true;
        try {
            List<FortuneState> before = snapshotFortuneState();
            g.applyBeforeScoring(this::chooseFortuneOption);
            showFortuneChanges(before);
        } finally {
            resolvingFortune = false;
        }

        ArrayList<Player> winners = new QuacksUtility().getBonusDieWinners(g.getPlayers());
        bonusDieTie = winners.size() > 1;
        for (int i = 0; i < numPlayers; i++) {
            Player player = g.getPlayers().get(i);
            if (winners.contains(player)) {
                rollBonusDie(player, i);
                if (g.hasFortune(FortuneRule.THE_POT_IS_FULL)) bonusDieRolls[i] = g.rollBonusDie(player);
            }
        }

        for (int i = 0; i < numPlayers; i++) {
            playerCoins[i] = scoringCoins(g.getPlayers().get(i));
        }

        resolveBlackChips();
        for (int i = 0; i < numPlayers; i++) {
            int index = g.playerInTurnOrder(i);
            Player p = g.getPlayers().get(index);
            ArrayList<PlacedChip> placed = p.getPot().getPlacedChips();
            if (g.getSet() == 1) {
                for (int j = Math.max(0, placed.size() - 2); j < placed.size(); j++) {
                    if (placed.get(j).getChip().getColor() == ChipColor.GREEN) {
                        p.addRubies(1);
                        rubiesEarned[index]++;
                    }
                }
            }
        }
        resolvePurpleChips();

        // ruby spaces are counted after the ingredient effects
        for (int i = 0; i < numPlayers; i++) {
            Player p = g.getPlayers().get(i);
            if (scoringRuby(p)) {
                int rubies = g.hasFortune(FortuneRule.ITS_SHINING_EXTRA_BRIGHT) ? 2 : 1;
                p.addRubies(rubies);
                rubiesEarned[i] += rubies;
                if (g.hasFortune(FortuneRule.LUCKY_DEVIL)) {
                    p.addCurrentScore(2);
                    addFortuneEffect(i, diceImages[0], "+2 VP");
                }
            }
        }

        evalPlayer = 0;
        prepareEvaluation();
    }

    private int blackChipCount(Player p) {
        int count = 0;
        for (PlacedChip pc : p.getPot().getPlacedChips()) {
            if (pc.getChip().getColor() == ChipColor.BLACK)
                count++;
        }
        return count;
    }

    private boolean areNeighbors(int first, int second) {
        if (numPlayers <= 3)
            return first != second;

        // player positions are top-left, top-right, bottom-left, bottom-right
        return (first == 0 && (second == 1 || second == 2))
                || (first == 1 && (second == 0 || second == 3))
                || (first == 2 && (second == 0 || second == 3))
                || (first == 3 && (second == 1 || second == 2));
    }

    private void resolveBlackChips() {
        for (int i = 0; i < numPlayers; i++) {
            Player player = g.getPlayers().get(i);
            int count = blackChipCount(player);
            // zero vs zero don't get anything
            if (count == 0) continue;
            if (numPlayers == 2) {
                int other = blackChipCount(g.getPlayers().get(1 - i));
                if (count >= other) player.moveDroplet(1);
                if (count > other) {
                    player.addRubies(1);
                    rubiesEarned[i]++;
                }
                continue;
            }

            int neighbors = 0;
            int beaten = 0;
            for (int j = 0; j < numPlayers; j++) {
                if (areNeighbors(i, j)) {
                    neighbors++;
                    if (count > blackChipCount(g.getPlayers().get(j)))
                        beaten++;
                }
            }
            if (beaten > 0)
                player.moveDroplet(1);
            if (beaten == neighbors && neighbors > 0) {
                player.addRubies(1);
                rubiesEarned[i]++;
            }
        }
    }

    private void resolvePurpleChips() {
        if (g.getSet() == 4) {
            resolvingFortune = true;
            try {
                g.applyPurpleExchanges(this::chooseFortuneOption);
            } finally {
                resolvingFortune = false;
            }
            return;
        }
        if (g.getSet() != 1)
            return;

        for (int turn = 0; turn < numPlayers; turn++) {
            int i = g.playerInTurnOrder(turn);
            Player p = g.getPlayers().get(i);
            int count = 0;
            for (PlacedChip pc : p.getPot().getPlacedChips()) {
                if (pc.getChip().getColor() == ChipColor.PURPLE)
                    count++;
            }

            if (count >= 1)
                p.addCurrentScore(1);
            if (count >= 2) {
                p.addRubies(1);
                rubiesEarned[i]++;
            }
            if (count >= 3) {
                p.addCurrentScore(1);
                moveDropletForward(p, 1);
            }
        }
    }

    private void prepareEvaluation() {
        while (evalPlayer < numPlayers) {
            Player p = g.getPlayers().get(evalPlayer);
            if ((p.isExploded() || p.getPot().isExploded()) && !p.getPot().isExplosionProtected()) {
                waitingForExplosionChoice = true;
                repaint();
                return;
            }
            p.addCurrentScore(scoringVP(p));
            evaluated[evalPlayer] = true;
            evalPlayer++;
        }
        waitingForExplosionChoice = false;
        waitingForPurchase = false;
        evaluationReadyForBuying = true;
        screenPrompt = "Evaluation complete";
        repaint();
    }

    private void startBuying() {
        waitingForPurchase = false;
    }
    private void chooseExplosionReward(boolean keepVP) {
        Player p = g.getPlayers().get(evalPlayer);
        if (keepVP) {
            p.addCurrentScore(scoringVP(p));
            playerCoins[evalPlayer] = 0;
        } else {
            playerCoins[evalPlayer] = scoringCoins(p);
        }
        evaluated[evalPlayer] = true;
        waitingForExplosionChoice = false;
        evalPlayer++;
        prepareEvaluation();
    }

    private void moveDropletForward(Player p, int spaces) {
        p.moveDroplet(spaces);
        repaint();
    }

    private void rollBonusDie(Player p, int index) {
        dieRolls[index] = g.rollBonusDie(p);
    }

    private void nextBuyingPlayer() {
        activeBuyer = -1;
        selectedBook = null;
        selectedColor = null;
        selectedBookIndex = -1;
        Arrays.fill(tierBoxes, null);
        boolean allDone = true;
        for (boolean done : buyingDone)
            if (!done) allDone = false;
        if (allDone) {
            buyingFinished = true;
            waitingForPurchase = false;
            startFlaskRefill();
        }
    }

    private void finishBuying() {
        if (activeBuyer >= 0) {
            buyingDone[activeBuyer] = true;
            activeBuyer = -1;
            selectedBook = null;
            selectedColor = null;
            selectedBookIndex = -1;
            Arrays.fill(tierBoxes, null);
        }
        nextBuyingPlayer();
    }

    private void startFlaskRefill() {
        waitingForRefill = true;
        for (int i = 0; i < numPlayers; i++) {
            Player p = g.getPlayers().get(i);
            if (g.hasFortune(FortuneRule.MAGIC_POTION) && !p.isFlaskFull()) {
                p.refillFlask();
                addFortuneEffect(i, gameImages[flaskIndex[i]], "+1 FLASK REFILL");
            }
            // Even with a full flask, a player may spend 2 rubies to move the droplet.
            refillDone[i] = p.getRubies() < 2;
        }
        // Keep the Spend Rubies phase visible even when nobody can afford an action.
        // In that case the player can press the scroll-style Continue button.
        repaint();
    }

    // choice: 0 = move droplet, 1 = refill flask, 2 = spend nothing
    private void refillChoice(int playerIndex, int choice) {
        if (!waitingForRefill || playerIndex < 0 || playerIndex >= numPlayers || refillDone[playerIndex])
            return;
        Player p = g.getPlayers().get(playerIndex);
        if (choice == 0 && p.getDropletPos() < 53 && p.spendRubies(2)) {
            moveDropletForward(p, 1);
        } else if (choice == 1 && !p.isFlaskFull() && p.spendRubies(2)) {
            p.refillFlask();
        }
        // Choosing SKIP, or lacking enough rubies, ends this player's choice.
        refillDone[playerIndex] = true;
        if (allRefillDone()) finishRound();
        repaint();
    }

    private void finishRound() {
        waitingForRefill = false;
        g.startNewRound();
        if (g.getPhase() == QuacksGame.Phase.END) {
            screenPrompt = "GAME OVER";
            repaint();
            return;
        }
        Arrays.fill(dieRolls, -1);
        Arrays.fill(bonusDieRolls, -1);
        bonusDieTie = false;
        Arrays.fill(evaluated, false);
        Arrays.fill(buyingDone, false);
        Arrays.fill(refillDone, false);
        Arrays.fill(rubiesEarned, 0);
        fortuneEffects.forEach(List::clear);
        Arrays.fill(playerCoins, 0);
        Arrays.fill(buysMade, 0);
        for (HashSet<ChipColor> colors : boughtColors) colors.clear();
        evalPlayer = 0;
        pendingChip = null;
        pendingChipPlayer = -1;
        waitingForFlask = false;
        waitingForExplosionChoice = false;
        waitingForPurchase = false;
        evaluationReadyForBuying = false;
        buyingFinished = false;
        shopOpened = false;
        activeBuyer = -1;
        screenPrompt = "New round! Click the Fortune card.";
        repaint();
    }

    private void chooseBook(int index) {
        if (activeBuyer < 0 || index < 0 || index >= books.size() || buysMade[activeBuyer] >= 2)
            return;
        ChipColor color = BOOK_COLORS[index];
        if (!g.isIngredientUnlocked(color) || boughtColors[activeBuyer].contains(color))
            return;
        selectedColor = color;
        selectedBookIndex = index;
        selectedBook = new IngredientBook(g.getSet(), color, books.get(index));
        Rectangle b = bookBox[index];
        int count = getTierCount(color);
        int leftWidth = b.width / 2 - 12;
        for (int i = 0; i < tierBoxes.length; i++) {
            if (i < count) {
                int w = leftWidth / count;
                tierBoxes[i] = new Rectangle(b.x + 8 + i * w, b.y + 10, w, b.height - 20);
            } else tierBoxes[i] = null;
        }
    }

    private void selectChipValue(int index) {
        if (activeBuyer < 0 || selectedBook == null || index < 0 || index >= getTierCount(selectedColor))
            return;
        int value = selectedColor == ChipColor.ORANGE || selectedColor == ChipColor.BLACK
                ? 1 : (index == 0 ? 1 : index == 1 ? 2 : 4);
        int cost = selectedBook.getCost(index);
        if (cost < 0 || cost > playerCoins[activeBuyer])
            return;
        Player p = g.getPlayers().get(activeBuyer);
        p.addChipToBag(new Chip(selectedColor, value));
        playerCoins[activeBuyer] -= cost;
        boughtColors[activeBuyer].add(selectedColor);
        buysMade[activeBuyer]++;
        selectedBook = null;
        selectedColor = null;
        selectedBookIndex = -1;
        Arrays.fill(tierBoxes, null);
        if (buysMade[activeBuyer] >= 2)
            finishBuying();
    }

    private void handleYesNo(int playerIndex, boolean yes) {
        if (waitingForFlask && pendingChipPlayer == playerIndex) {
            Player p = g.getPlayers().get(playerIndex);
            Chip chip = pendingChip;
            pendingChip = null;
            pendingChipPlayer = -1;
            waitingForFlask = false;
            if (yes) {
                p.useFlask();
                p.getBag().returnChip(chip);
            } else {
                placeDrawnChip(playerIndex, chip);
            }
        } else if (waitingForExplosionChoice && evalPlayer == playerIndex) {
            chooseExplosionReward(yes);
        } else if (waitingForRefill && !refillDone[playerIndex]) {
            refillChoice(playerIndex, yes ? 0 : 2);
        } else if (waitingForPurchase && activeBuyer == playerIndex) {
            if (yes && selectedBook != null) {
                for (int i = 0; i < getTierCount(selectedColor); i++) {
                    if (selectedBook.getCost(i) <= playerCoins[activeBuyer]) {
                        selectChipValue(i);
                        break;
                    }
                }
            } else if (!yes) {
                if (selectedBook != null) {
                    selectedBook = null;
                    selectedColor = null;
                    selectedBookIndex = -1;
                    Arrays.fill(tierBoxes, null);
                } else {
                    finishBuying();
                }
            }
        } else if (waitingForPurchase && activeBuyer < 0 && yes && !buyingDone[playerIndex]) {
            activeBuyer = playerIndex;
        } else if (waitingForPurchase && activeBuyer < 0 && !yes && !buyingDone[playerIndex]) {
            buyingDone[playerIndex] = true;
            nextBuyingPlayer();
        }
    }

    // ---------------------------------------------------------------- mouse and keys
    private void handleMouseAction(MouseEvent e) {
        if (e.getButton() != MouseEvent.BUTTON1) return;
        requestFocusInWindow();
        if (getWidth() <= 0 || getHeight() <= 0) return;
        int x = e.getX() * ART_WIDTH / getWidth();
        int y = e.getY() * ART_HEIGHT / getHeight();
        if (fortunePrompt != null) {
            for (int i = 0; i < fortunePrompt.options().size(); i++) {
                if (fortunePrompt.optionBounds(i).contains(x, y)) {
                    selectFortuneOption(i);
                    break;
                }
            }
            return;
        }
        if (resolvingFortune) return;
        setupBoxes();

        if (scoreboard.contains(x, y)) {
            showScoringTrackPanel(g);
        } else if (evaluationReadyForBuying && !shopOpened && goToShopButton.contains(x, y)) {
            openShop();
        } else if (waitingForFlask) {
            int i = pendingChipPlayer;
            if (flaskYesBox[i].contains(x, y) || flaskBox[i].contains(x, y))
                handleYesNo(i, true);
            else if (flaskNoBox[i].contains(x, y))
                handleYesNo(i, false);
        } else if (waitingForRefill) {
            if (allRefillDone() && rubyContinueButton.contains(x, y)) {
                finishRound();
            }
            for (int i = 0; i < numPlayers; i++) {
                if (refillDone[i]) continue;
                if (dropletSpendBox[i].contains(x, y) && g.getPlayers().get(i).getDropletPos() < 53)
                    refillChoice(i, 0);
                else if (flaskSpendBox[i].contains(x, y) && !g.getPlayers().get(i).isFlaskFull())
                    refillChoice(i, 1);
                else if (skipRubyBox[i].contains(x, y))
                    refillChoice(i, 2);
            }
        } else if (waitingForExplosionChoice) {
            int i = evalPlayer;
            if (keepVPBox[i].contains(x, y))
                handleYesNo(i, true);
            else if (keepCoinsBox[i].contains(x, y))
                handleYesNo(i, false);
        } else if (waitingForPurchase && !buyingFinished) {
            if (activeBuyer < 0) {
                for (int i = 0; i < numPlayers; i++) {
                    if (!buyingDone[i] && (buyYesBox[i].contains(x, y) || buyBox[i].contains(x, y))) {
                        activeBuyer = i;
                        break;
                    }
                }
            } else if (selectedBook == null) {
                if (buyBox[activeBuyer].contains(x, y)) {
                    finishBuying();
                } else {
                    for (int i = 0; i < bookBox.length; i++) {
                        if (bookBox[i].contains(x, y)) {
                            chooseBook(i);
                            break;
                        }
                    }
                }
            } else {
                for (int i = 0; i < tierBoxes.length; i++) {
                    if (tierBoxes[i] != null && tierBoxes[i].contains(x, y)) {
                        selectChipValue(i);
                        break;
                    }
                }
            }
        } else if (instruction.contains(x, y)) {
            showInstructionsPanel(true);
        } else if (g.getPhase() == QuacksGame.Phase.FORTUNE && (scroll.contains(x, y) || fortune.contains(x, y))) {
            advanceFortune();
        } else if (g.getPhase() == QuacksGame.Phase.POTION) {
            for (int i = 0; i < g.getPlayers().size(); i++) {
                if (stopBox[i].contains(x, y)) {
                    if (canStop(i)) stopPlayer(g.getPlayers().get(i));
                    break;
                }
                if (bagBox[i].contains(x, y)) {
                    drawChip(i);
                    break;
                }
            }
        }
        repaint();
    }

    @Override
    public void keyTyped(KeyEvent e) {

    }

    // every player has their own keys, look at DRAW_KEYS and STOP_KEYS
    @Override
    public void keyPressed(KeyEvent e) {
        if (fortunePrompt != null) {
            selectFortuneOption(e.getKeyCode() - KeyEvent.VK_1);
            return;
        }
        if (resolvingFortune) return;
        if (e.getKeyCode() == KeyEvent.VK_ENTER && g.getPhase() == QuacksGame.Phase.FORTUNE) {
            advanceFortune();
            return;
        }
        for (int i = 0; i < g.getPlayers().size(); i++) {
            if (e.getKeyCode() == DRAW_KEYS[i]) {
                if (waitingForFlask || waitingForExplosionChoice || waitingForPurchase || waitingForRefill)
                    handleYesNo(i, true);
                else
                    drawChip(i);
            } else if (e.getKeyCode() == STOP_KEYS[i]) {
                if (waitingForFlask || waitingForExplosionChoice || waitingForPurchase || waitingForRefill)
                    handleYesNo(i, false);
                else if (canStop(i))
                    stopPlayer(g.getPlayers().get(i));
            }
        }
        repaint();
    }

    @Override
    public void keyReleased(KeyEvent e) {

    }

    @Override
    public void mouseClicked(MouseEvent e) {
        // Handled on mousePressed so clicks respond immediately and consistently.
    }

    @Override
    public void mousePressed(MouseEvent e) {
        handleMouseAction(e);
    }

    @Override
    public void mouseReleased(MouseEvent e) {

    }

    @Override
    public void mouseEntered(MouseEvent e) {
        mouseMoved(e);
    }

    @Override
    public void mouseExited(MouseEvent e) {
        hoveredBag = -1;
        repaint();
    }

    @Override
    public void mouseMoved(MouseEvent e) {
        if (bagBox == null || getWidth() == 0 || getHeight() == 0) return;
        int x = e.getX() * ART_WIDTH / getWidth();
        int y = e.getY() * ART_HEIGHT / getHeight();
        int bag = -1;
        int brewer = g.getFinalRoundBrewerIndex();
        for (int i = 0; i < bagBox.length; i++) {
            if ((brewer < 0 || brewer == i) && bagBox[i].contains(x, y)) {
                bag = i;
                break;
            }
        }
        if (hoveredBag != bag) {
            hoveredBag = bag;
            repaint();
        }
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        mouseMoved(e);
    }
}
