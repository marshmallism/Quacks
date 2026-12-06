package front;

import back.*;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.image.BufferedImage;
import java.util.*;

import static front.QuacksRunner.*;

public class GameScreenPanel extends JPanel implements MouseListener, KeyListener {
    private static final int ART_WIDTH = 1920;
    private static final int ART_HEIGHT = 1080;

    private static final int[][] SPACES = {
            {349, 155}, {392, 163}, {422, 140}, {397, 110}, {354, 105}, {310, 118}, {280, 145}, {292, 180}, {327, 205}, {370, 210},
            {422, 198}, {462, 178}, {475, 144}, {465, 112}, {435, 84}, {392, 75}, {347, 69}, {305, 75}, {262, 90}, {235, 118},
            {225, 155}, {237, 193}, {267, 220}, {305, 245}, {357, 252}, {410, 252}, {457, 235}, {495, 210}, {522, 170}, {530, 134},
            {522, 99}, {492, 75}, {462, 55}, {415, 38}, {372, 35}, {325, 35}, {280, 45}, {242, 60}, {207, 78}, {180, 108},
            {172, 145}, {165, 180}, {175, 217}, {212, 248}, {252, 274}, {302, 288}, {355, 294}, {410, 293}, {462, 282}, {512, 262},
            {550, 234}, {567, 202}, {572, 155}, {563, 105}
    };

    private static final int CAULDRON_W = 512;
    private static final int CAULDRON_H = 340;
    private static final int[] SLOT_X = {46, 1334, 73, 1348};
    private static final int[] SLOT_Y = {191, 198, 617, 617};
    private static final int[] BAG_X = {560, 1213, 583, 1231};
    private static final int[] BAG_Y = {413, 420, 840, 844};
    private static final int[] STATS_X = {363, 1589, 345, 1688};
    private static final int[] STATS_Y = {572, 578, 994, 994};
    private static final String[] COLORS = {"red", "gold", "blue", "green"};
    private static final int[] DRAW_KEYS = {KeyEvent.VK_Q, KeyEvent.VK_P, KeyEvent.VK_Z, KeyEvent.VK_N};
    private static final int[] STOP_KEYS = {KeyEvent.VK_A, KeyEvent.VK_L, KeyEvent.VK_X, KeyEvent.VK_M};

    private final Rectangle instruction = new Rectangle(658, 20, 281, 100);
    private final Rectangle scoreboard = new Rectangle(990, 20, 281, 100);
    private final Rectangle fortune = new Rectangle(807, 778, 116, 191);
    private final Rectangle shownCard = new Rectangle(1000, 781, 132, 188);
    private final Rectangle scroll = new Rectangle(840, 962, 281, 118);

    private final Rectangle[] bookBox = {
            new Rectangle(685, 156, 175, 112),
            new Rectangle(685, 282, 175, 112),
            new Rectangle(685, 408, 175, 112),
            new Rectangle(685, 534, 175, 112),
            new Rectangle(1055, 156, 175, 112),
            new Rectangle(1055, 282, 175, 112),
            new Rectangle(1055, 408, 175, 112)
    };

    private Rectangle[] cauldronBox, bagBox, drawBox, stopBox, flaskBox;
    private Rectangle[] flaskYesBox, flaskNoBox;
    private Rectangle[] dropletSpendBox, flaskSpendBox, skipRubyBox, vpSpendBox;
    private Rectangle[] keepVPBox, keepCoinsBox;
    private Rectangle[] secondChanceYesBox, secondChanceNoBox;
    private Rectangle[] savedRedPlaceBox, savedRedKeepBox;
    private int[] statsX, statsY;

    public final QuacksGame g;
    private final int numPlayers;
    private boolean shopOpened = false;
    // Bag contents can be inspected only before the Fortune card starts the round.
    private boolean bagContentsOpen = false;
    private int bagContentsPlayer = -1;
    private final Rectangle bagContentsCloseButton = new Rectangle(850, 690, 220, 58);

    private BufferedImage[] diceImages;
    private BufferedImage bg, fortuneBack, scrollImage, emptyFlask, instructionScoreboardPlank;
    private BufferedImage[] gameImages;
    private final BufferedImage[] droplets = new BufferedImage[4];
    private final BufferedImage[] ratStones = new BufferedImage[4];
    private final ArrayList<BufferedImage> books = new ArrayList<>();
    private final HashMap<String, BufferedImage> chipImages = new HashMap<>();
    private final int[] flaskIndex = {4, 6, 1, 3};
    private static final Font UI_FONT = new Font("Georgia", Font.BOLD, 20);

    private final ArrayList<Rectangle> modalOptionBoxes = new ArrayList<>();
    private final Rectangle goToShopButton = new Rectangle(730, 520, 460, 112);
    private final Rectangle rubyContinueButton = new Rectangle(760, 520, 400, 112);
    private final Rectangle finalScoreboardButton = new Rectangle(760, 625, 400, 78);
    private final Rectangle newGameButton = new Rectangle(760, 740, 400, 105);

    public GameScreenPanel(int numPlayers, int set) {
        this.numPlayers = numPlayers;
        this.g = new QuacksGame(numPlayers, set);

        flaskYesBox = new Rectangle[numPlayers];
        flaskNoBox = new Rectangle[numPlayers];
        dropletSpendBox = new Rectangle[numPlayers];
        flaskSpendBox = new Rectangle[numPlayers];
        skipRubyBox = new Rectangle[numPlayers];
        vpSpendBox = new Rectangle[numPlayers];
        keepVPBox = new Rectangle[numPlayers];
        keepCoinsBox = new Rectangle[numPlayers];
        secondChanceYesBox = new Rectangle[numPlayers];
        secondChanceNoBox = new Rectangle[numPlayers];
        savedRedPlaceBox = new Rectangle[numPlayers];
        savedRedKeepBox = new Rectangle[numPlayers];

        loadArtwork(set);
        addMouseListener(this);
        addKeyListener(this);
        setFocusable(true);
    }

    private void loadArtwork(int set) {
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
            fortuneBack = trim(ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/Fortune Cards/FBack.png"))));
            scrollImage = ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/Background/Scroll.png")));

            for (int i = 0; i < 4; i++) {
                droplets[i] = trim(ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/The Circles/droplet_" + COLORS[i] + ".png"))));
                ratStones[i] = trim(ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/The Circles/rat_stone_" + COLORS[i] + ".png"))));
            }
            for (int i = 0; i < 7; i++) {
                gameImages[i] = trim(gameImages[i]);
            }
            emptyFlask = trim(ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/FlaskBagRubyExplosion/EmptyFlask.png"))));

            String black = numPlayers == 2 ? "2players" : "3plus_players";
            books.add(readBook("orange_pumpkin_all-sets"));
            books.add(readBook("blue_crowskull_set" + set));
            books.add(readBook("red_toadstool_set" + set));
            books.add(readBook("black_hawkmoth_" + black));
            books.add(readBook("green_spider_set" + set));
            books.add(readBook("yellow_mandrake_set" + set));
            books.add(readBook("purple_ghostsbreath_set" + set));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private BufferedImage readBook(String name) throws Exception {
        return trim(ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/Sets/book_" + name + ".png"))));
    }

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
        if (maxX < 0) return img;
        return img.getSubimage(minX, minY, maxX - minX + 1, maxY - minY + 1);
    }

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

    private void setupBoxes() {
        cauldronBox = new Rectangle[numPlayers];
        bagBox = new Rectangle[numPlayers];
        drawBox = new Rectangle[numPlayers];
        stopBox = new Rectangle[numPlayers];
        flaskBox = new Rectangle[numPlayers];
        statsX = new int[numPlayers];
        statsY = new int[numPlayers];

        int move = numPlayers == 2 ? 200 : 0;
        int bw = 106;
        int bh = 121;
        for (int i = 0; i < numPlayers; i++) {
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

            flaskYesBox[i] = new Rectangle(flaskBox[i].x - 8, flaskBox[i].y + flaskBox[i].height + 22, 48, 23);
            flaskNoBox[i] = new Rectangle(flaskBox[i].x + 43, flaskBox[i].y + flaskBox[i].height + 22, 48, 23);
            dropletSpendBox[i] = new Rectangle(flaskBox[i].x - 52, flaskBox[i].y + flaskBox[i].height + 22, 54, 23);
            flaskSpendBox[i] = new Rectangle(flaskBox[i].x + 5, flaskBox[i].y + flaskBox[i].height + 22, 48, 23);
            vpSpendBox[i] = new Rectangle(flaskBox[i].x + 56, flaskBox[i].y + flaskBox[i].height + 22, 48, 23);
            skipRubyBox[i] = new Rectangle(flaskBox[i].x + 107, flaskBox[i].y + flaskBox[i].height + 22, 46, 23);

            int sideX = cauldronBox[i].x + (i % 2 == 0 ? 435 : -105);
            keepVPBox[i] = new Rectangle(sideX, cauldronBox[i].y + 35, 92, 27);
            keepCoinsBox[i] = new Rectangle(sideX, cauldronBox[i].y + 66, 92, 27);
            secondChanceYesBox[i] = new Rectangle(sideX, cauldronBox[i].y + 35, 96, 27);
            secondChanceNoBox[i] = new Rectangle(sideX, cauldronBox[i].y + 66, 96, 27);
            savedRedPlaceBox[i] = new Rectangle(sideX, cauldronBox[i].y + 35, 96, 27);
            savedRedKeepBox[i] = new Rectangle(sideX, cauldronBox[i].y + 66, 96, 27);
        }
    }

    // ---------------------------------------------------------------- Rendering
    @Override
    protected void paintComponent(Graphics gr) {
        super.paintComponent(gr);
        Graphics2D g2 = (Graphics2D) gr;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.drawImage(bg, 0, 0, getWidth(), getHeight(), null);

        g2.scale(getWidth() / (double) ART_WIDTH, getHeight() / (double) ART_HEIGHT);
        setupBoxes();

        drawTop(g2);
        drawBooks(g2);
        drawPlayers(g2);
        drawFortune(g2);
        drawStatusBanner(g2);
        drawPhaseComment(g2);
        drawShopPrompt(g2);
        drawRubyContinue(g2);
        drawModalOverlay(g2);
        drawBagContentsOverlay(g2);
        if (g.getPhase() == QuacksGame.Phase.END) {
            drawGameOverOverlay(g2);
        }
    }

    private void drawTop(Graphics2D g2) {
        g2.setPaint(new GradientPaint(0, 42, new Color(98, 54, 26), 0, 105, new Color(66, 35, 15)));
        g2.fillRoundRect(35, 35, 490, 88, 18, 18);
        g2.setPaint(null);
        g2.setStroke(new BasicStroke(2));
        g2.setColor(new Color(207, 168, 84));
        g2.drawRoundRect(35, 35, 490, 88, 18, 18);
        g2.setStroke(new BasicStroke(1));
        drawText(g2, "ROUND " + Math.min(g.getRound(), 9) + " / 9  (SET " + g.getSet() + ")", 280, 68, 440, 25, new Color(248, 228, 170));

        QuacksGame.PromptType pt = g.getPromptType();
        String phaseTitle = switch (g.getPhase()) {
            case FORTUNE -> "FORTUNE CARD PHASE";
            case POTION -> pt == QuacksGame.PromptType.SAVED_RED_CHIP ? "PLACE SAVED RED CHIPS?" : "BREWING PHASE";
            case EVALUATION -> {
                if (pt == QuacksGame.PromptType.EXPLOSION_REWARD) yield "EXPLOSION REWARD";
                else if (pt == QuacksGame.PromptType.REFILL_OR_TRADE) yield g.getRound() == 9 ? "SPEND RUBIES & COINS FOR VP" : "SPEND RUBIES";
                else if (g.isEvaluationReadyForBuying()) yield "BUYING PHASE";
                else yield "EVALUATION PHASE";
            }
            case END -> "GAME OVER";
        };
        drawText(g2, phaseTitle, 280, 101, 455, 20, new Color(255, 226, 164));
        g2.drawImage(instructionScoreboardPlank, 590, 0, 757, 155, null);
    }

    private void drawBooks(Graphics2D g2) {
        int visibleCount = g.getRound() >= 3 ? 7 : (g.getRound() >= 2 ? 6 : 5);
        for (int i = 0; i < visibleCount && i < books.size(); i++) {
            drawFit(g2, books.get(i), bookBox[i]);
        }
    }

    private void drawPlayers(Graphics2D g2) {
        ArrayList<Player> players = g.getPlayers();
        QuacksGame.PromptType pt = g.getPromptType();
        int promptIdx = g.getPromptPlayerIndex();

        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            Rectangle c = cauldronBox[i];
            g2.drawImage(gameImages[7], c.x, c.y, c.width, c.height, null);
            drawEvaluationHighlight(g2, i, c);

            int size = c.width * 65 / 1000;
            for (PlacedChip pc : p.getPot().getPlacedChips()) {
                int pos = Math.max(0, Math.min(53, pc.getPosition()));
                int x = c.x + SPACES[pos][0] * c.width / 771;
                int y = c.y + SPACES[pos][1] * c.height / 467;
                BufferedImage chip = chipImage(pc.getChip());
                if (chip != null) g2.drawImage(chip, x - size / 2, y - size / 2, size, size, null);
            }

            int drop = Math.max(0, Math.min(53, p.getDropletPos()));
            int dropX = c.x + SPACES[drop][0] * c.width / 771 - size * 6 / 10;
            int dropY = c.y + SPACES[drop][1] * c.height / 467 - size * 6 / 10;
            g2.drawImage(droplets[i], dropX, dropY, size * 12 / 10, size * 12 / 10, null);

            if (p.getRatTails() > 0 && ratStones[i] != null) {
                int ratPos = Math.max(0, Math.min(53, p.getPot().getStartSpace()));
                int ratX = c.x + SPACES[ratPos][0] * c.width / 771 - size * 6 / 10;
                int ratY = c.y + SPACES[ratPos][1] * c.height / 467 - size * 6 / 10;
                g2.drawImage(ratStones[i], ratX, ratY, size * 12 / 10, size * 12 / 10, null);
            }

            ArrayList<Chip> savedReds = p.getPot().getSavedRedChips();
            for (int r = 0; r < savedReds.size(); r++) {
                BufferedImage rcImg = chipImage(savedReds.get(r));
                if (rcImg != null) g2.drawImage(rcImg, c.x + 15 + r * 34, c.y + c.height - 46, 32, 32, null);
            }

            BufferedImage flask = p.isFlaskFull() ? gameImages[flaskIndex[i]] : emptyFlask;
            g2.drawImage(flask, flaskBox[i].x, flaskBox[i].y, flaskBox[i].width, flaskBox[i].height, null);
            g2.drawImage(gameImages[0], bagBox[i].x, bagBox[i].y, bagBox[i].width, bagBox[i].height, null);

            g2.setColor(new Color(35, 25, 15, 130));
            if (!g.canPlayerDraw(i)) g2.fillRoundRect(drawBox[i].x, drawBox[i].y, drawBox[i].width, drawBox[i].height, 8, 8);
            if (!g.canPlayerStop(i)) g2.fillRoundRect(stopBox[i].x, stopBox[i].y, stopBox[i].width, stopBox[i].height, 8, 8);

            drawText(g2, KeyEvent.getKeyText(DRAW_KEYS[i]) + " = YES   " + KeyEvent.getKeyText(STOP_KEYS[i]) + " = NO",
                    bagBox[i].x + bagBox[i].width / 2, bagBox[i].y + bagBox[i].height + 25, 150, 19, new Color(42, 23, 9));

            if (!p.isFlaskFull() && pt != QuacksGame.PromptType.REFILL_OR_TRADE) {
                drawText(g2, "FLASK EMPTY", flaskBox[i].x + flaskBox[i].width / 2,
                        flaskBox[i].y + flaskBox[i].height + 19, 115, 18, new Color(105, 35, 20));
            }

            if ((pt == QuacksGame.PromptType.FLASK || pt == QuacksGame.PromptType.WELL_STIRRED) && promptIdx == i) {
                drawText(g2, pt == QuacksGame.PromptType.WELL_STIRRED ? "WELL STIRRED?" : "USE FLASK?",
                        flaskBox[i].x + flaskBox[i].width / 2, flaskBox[i].y + flaskBox[i].height + 18, 125, 17, new Color(45, 25, 10));
                drawSmallButton(g2, flaskYesBox[i], "YES", new Color(55, 86, 43));
                drawSmallButton(g2, flaskNoBox[i], "NO", new Color(95, 45, 30));
            }

            if (pt == QuacksGame.PromptType.SECOND_CHANCE && promptIdx == i) {
                drawText(g2, "RESTART POT?", keepVPBox[i].x + 48, keepVPBox[i].y - 6, 115, 16, new Color(45, 25, 10));
                drawSmallButton(g2, secondChanceYesBox[i], "RESTART", new Color(55, 86, 43));
                drawSmallButton(g2, secondChanceNoBox[i], "CONTINUE", new Color(95, 45, 30));
            }

            if (pt == QuacksGame.PromptType.SAVED_RED_CHIP && promptIdx == i && !p.getPot().getSavedRedChips().isEmpty()) {
                Chip nextRed = p.getPot().getSavedRedChips().get(0);
                drawText(g2, "RED " + nextRed.getValue() + "?", savedRedPlaceBox[i].x + 48, savedRedPlaceBox[i].y - 6, 110, 16, new Color(45, 25, 10));
                drawSmallButton(g2, savedRedPlaceBox[i], "PLACE", new Color(55, 86, 43));
                drawSmallButton(g2, savedRedKeepBox[i], "SAVE", new Color(95, 45, 30));
            }

            if (pt == QuacksGame.PromptType.REFILL_OR_TRADE && !g.isRefillDone(i)) {
                boolean isR9 = g.getRound() == 9;
                drawText(g2, isR9 ? "END OF GAME TRADES" : "SPEND 2 RUBIES?",
                        flaskBox[i].x + flaskBox[i].width / 2, flaskBox[i].y + flaskBox[i].height + 18, 170, 15, new Color(25, 12, 4));
                if (!isR9 && p.getDropletPos() < 53 && p.getRubies() >= 2)
                    drawSmallButton(g2, dropletSpendBox[i], "DROPLET", new Color(55, 86, 43));
                if (!isR9 && !p.isFlaskFull() && p.getRubies() >= 2)
                    drawSmallButton(g2, flaskSpendBox[i], "FLASK", new Color(75, 85, 125));
                if (isR9 && (p.getRubies() >= 2 || g.getPlayerCoins(i) >= 5))
                    drawSmallButton(g2, vpSpendBox[i], "+1 VP", new Color(135, 95, 30));
                drawSmallButton(g2, skipRubyBox[i], "DONE", new Color(95, 45, 30));
            }

            if (g.getDieRoll(i) >= 0) {
                g2.drawImage(diceImages[g.getDieRoll(i)], c.x + c.width - 95, c.y + 12, 75, 75, null);
            }

            if (p.isExploded() || p.getPot().isExploded()) {
                BufferedImage boom = gameImages[2];
                if (boom != null) {
                    int maxW = c.width * 58 / 100;
                    int maxH = c.height * 54 / 100;
                    double scale = Math.min(maxW / (double) boom.getWidth(), maxH / (double) boom.getHeight());
                    int ew = Math.max(1, (int) Math.round(boom.getWidth() * scale));
                    int eh = Math.max(1, (int) Math.round(boom.getHeight() * scale));
                    g2.drawImage(boom, c.x + (c.width - ew) / 2, c.y + (c.height - eh) / 2, ew, eh, null);
                }
            }

            if (g.isRubyEarned(i)) {
                g2.drawImage(gameImages[5], c.x + c.width / 2 - 25, c.y + c.height - 8, 48, 48, null);
            }

            if (pt == QuacksGame.PromptType.EXPLOSION_REWARD && promptIdx == i) {
                drawSmallButton(g2, keepVPBox[i], "KEEP VP", new Color(95, 50, 25));
                drawSmallButton(g2, keepCoinsBox[i], "KEEP COINS", new Color(95, 50, 25));
            }

            int coins = (g.getPhase() == QuacksGame.Phase.EVALUATION) ? g.getPlayerCoins(i) : g.getScoringCoins(p);
            String text = "COINS:" + coins + " RUBY:" + p.getRubies() + " VP:" + (p.getTotalScore() + p.getCurrentScore());
            drawText(g2, text, statsX[i], statsY[i], 320, 26, new Color(20, 12, 5));
        }
    }

    private void drawFortune(Graphics2D g2) {
        drawFit(g2, fortuneBack, fortune);
        FortuneCard card = g.getCurrentFortune();
        if (card != null) drawFit(g2, card.getImage(), shownCard);
        g2.drawImage(scrollImage, scroll.x, scroll.y, scroll.width, scroll.height, null);
        drawText(g2, "CLICK CARD", 980, 1022, 137, 36, new Color(35, 22, 10));
        drawText(g2, "TO REVEAL FORTUNE", 980, 1049, 193, 27, new Color(35, 22, 10));
    }

    private void drawStatusBanner(Graphics2D g2) {
        String prompt = g.getLastLog();
        if (prompt == null || prompt.isEmpty()) return;
        g2.setColor(new Color(45, 26, 12, 200));
        g2.fillRoundRect(640, 680, 640, 56, 16, 16);
        g2.setColor(new Color(225, 185, 110));
        g2.setStroke(new BasicStroke(2f));
        g2.drawRoundRect(640, 680, 640, 56, 16, 16);
        g2.setStroke(new BasicStroke(1f));
        drawText(g2, prompt, 960, 715, 610, 19, new Color(255, 240, 200));
    }

    // Persistent reminder showing what players should currently be doing.
    private void drawPhaseComment(Graphics2D g2) {
        String comment;
        QuacksGame.PromptType pt = g.getPromptType();

        if (pt == QuacksGame.PromptType.MODAL_CHOICE) {
            comment = "Make a selection from the choices shown.";
        } else if (pt == QuacksGame.PromptType.EXPLOSION_REWARD) {
            comment = "Explosion reward: choose whether to keep your victory points or coins.";
        } else if (pt == QuacksGame.PromptType.REFILL_OR_TRADE) {
            comment = g.getRound() == 9
                    ? "Final round: trade 5 coins or 2 rubies for 1 VP, or select DONE."
                    : "Spend 2 rubies to advance your droplet or refill your flask, then select DONE.";
        } else if (pt == QuacksGame.PromptType.FLASK) {
            comment = "Flask prompt: choose YES to return the last white chip, or NO to keep it.";
        } else if (pt == QuacksGame.PromptType.WELL_STIRRED) {
            comment = "Well-stirred prompt: choose whether to use the available effect.";
        } else if (pt == QuacksGame.PromptType.SECOND_CHANCE) {
            comment = "Second chance: choose whether to restart your pot or continue.";
        } else if (pt == QuacksGame.PromptType.SAVED_RED_CHIP) {
            comment = "Choose whether to place the saved red chip or keep it for later.";
        } else {
            comment = switch (g.getPhase()) {
                case FORTUNE -> g.getCurrentFortune() == null
                        ? "Round setup: inspect your bag, then click the Fortune card to reveal it."
                        : "Fortune phase: follow the instruction on the revealed Fortune card.";
                case POTION -> "Brewing phase: draw ingredients or stop using your player keys or bag buttons.";
                case EVALUATION -> {
                    if (g.isEvaluationReadyForBuying()) {
                        yield "Shopping phase: purchase ingredients, then finish shopping to continue.";
                    }
                    yield "Scoring phase: resolve your pot, collect rewards, and complete scoring.";
                }
                case END -> "Game over: view the final scoreboard or start a new game.";
            };
        }

        int x = 30, y = 1010, w = 730, h = 52;
        g2.setColor(new Color(45, 26, 12, 220));
        g2.fillRoundRect(x, y, w, h, 14, 14);
        g2.setColor(new Color(207, 168, 84));
        g2.setStroke(new BasicStroke(2f));
        g2.drawRoundRect(x, y, w, h, 14, 14);
        g2.setStroke(new BasicStroke(1f));
        drawText(g2, comment, x + w / 2, y + 32, w - 28, 17, new Color(255, 240, 205));
    }

    private void drawShopPrompt(Graphics2D g2) {
        if (!g.isEvaluationReadyForBuying() || shopOpened || g.getPromptType() != QuacksGame.PromptType.NONE) return;
        drawText(g2, "SCORING COMPLETE", 960, 485, 650, 34, new Color(75, 39, 17));

        Rectangle b = goToShopButton;
        g2.setColor(new Color(20, 12, 6, 105));
        g2.fillRoundRect(b.x + 5, b.y + 7, b.width, b.height, 24, 24);
        g2.setPaint(new GradientPaint(b.x, b.y, new Color(151, 101, 49),
                b.x, b.y + b.height, new Color(75, 39, 17)));
        g2.fillRoundRect(b.x, b.y, b.width, b.height, 24, 24);
        g2.setPaint(null);
        g2.setStroke(new BasicStroke(4f));
        g2.setColor(new Color(225, 184, 105));
        g2.drawRoundRect(b.x + 2, b.y + 2, b.width - 4, b.height - 4, 21, 21);
        g2.setStroke(new BasicStroke(1f));

        drawText(g2, "ENTER THE SHOP", b.x + b.width / 2, b.y + 53, b.width - 75, 26, new Color(255, 239, 203));
        drawText(g2, "PURCHASE INGREDIENTS", b.x + b.width / 2, b.y + 81, b.width - 90, 14, new Color(239, 211, 161));
    }

    private void drawEvaluationHighlight(Graphics2D g2, int playerIndex, Rectangle cauldron) {
        if (g.getPhase() != QuacksGame.Phase.EVALUATION) return;
        QuacksGame.PromptType pt = g.getPromptType();
        boolean active = (pt == QuacksGame.PromptType.EXPLOSION_REWARD && g.getPromptPlayerIndex() == playerIndex)
                || (pt == QuacksGame.PromptType.REFILL_OR_TRADE && !g.isRefillDone(playerIndex));
        if (!active) return;

        Composite oldComposite = g2.getComposite();
        Color oldColor = g2.getColor();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.25f));
        g2.setColor(playerColor(playerIndex));
        g2.fillRoundRect(cauldron.x, cauldron.y, cauldron.width, cauldron.height, 20, 20);
        g2.setComposite(oldComposite);
        g2.setColor(oldColor);
    }

    private void drawRubyContinue(Graphics2D g2) {
        if (g.getPromptType() != QuacksGame.PromptType.REFILL_OR_TRADE || !g.allRefillsDone()) return;
        drawText(g2, g.getRound() == 9 ? "FINAL ROUND COMPLETE" : "SPEND RUBIES COMPLETE", 960, 485, 650, 34, new Color(42, 20, 7));
        if (scrollImage != null) {
            g2.drawImage(scrollImage, rubyContinueButton.x, rubyContinueButton.y,
                    rubyContinueButton.width, rubyContinueButton.height, null);
        }
        drawText(g2, g.getRound() == 9 ? "VIEW FINAL WINNER" : "CONTINUE TO NEXT ROUND",
                rubyContinueButton.x + rubyContinueButton.width / 2,
                rubyContinueButton.y + 68, rubyContinueButton.width - 35, 21, new Color(75, 42, 20));
    }

    private void drawModalOverlay(Graphics2D g2) {
        if (g.getPromptType() != QuacksGame.PromptType.MODAL_CHOICE) return;
        java.util.List<QuacksGame.ChoiceOption> options = g.getModalOptions();
        g2.setColor(new Color(20, 10, 4, 175));
        g2.fillRect(0, 0, ART_WIDTH, ART_HEIGHT);

        int panelW = 860;
        int panelH = 220 + options.size() * 64;
        int px = (ART_WIDTH - panelW) / 2;
        int py = (ART_HEIGHT - panelH) / 2;

        g2.setColor(new Color(44, 24, 11, 242));
        g2.fillRoundRect(px, py, panelW, panelH, 26, 26);
        g2.setColor(new Color(230, 190, 115));
        g2.setStroke(new BasicStroke(4f));
        g2.drawRoundRect(px, py, panelW, panelH, 26, 26);
        g2.setStroke(new BasicStroke(1f));

        drawText(g2, g.getModalTitle(), 960, py + 58, panelW - 60, 32, new Color(255, 226, 164));
        drawText(g2, g.getModalSubtitle(), 960, py + 98, panelW - 60, 21, new Color(250, 240, 215));

        modalOptionBoxes.clear();
        for (int i = 0; i < options.size(); i++) {
            Rectangle btn = new Rectangle(px + 90, py + 125 + i * 62, panelW - 180, 48);
            modalOptionBoxes.add(btn);
            drawSmallButton(g2, btn, options.get(i).getLabel(), new Color(115, 72, 32));
        }
    }

    private void drawBagContentsOverlay(Graphics2D g2) {
        if (!bagContentsOpen || bagContentsPlayer < 0 || bagContentsPlayer >= numPlayers) return;

        Player player = g.getPlayers().get(bagContentsPlayer);
        TreeMap<String, Integer> counts = new TreeMap<>();
        for (Chip chip : player.getBag().getAvailableChips()) {
            String name = chip.getColor().name() + " " + chip.getValue();
            counts.put(name, counts.getOrDefault(name, 0) + 1);
        }

        g2.setColor(new Color(20, 10, 4, 185));
        g2.fillRect(0, 0, ART_WIDTH, ART_HEIGHT);
        int px = 600, py = 220, pw = 720, ph = 600;
        g2.setColor(new Color(48, 27, 13, 248));
        g2.fillRoundRect(px, py, pw, ph, 28, 28);
        g2.setColor(new Color(235, 195, 115));
        g2.setStroke(new BasicStroke(4f));
        g2.drawRoundRect(px, py, pw, ph, 28, 28);
        g2.setStroke(new BasicStroke(1f));

        drawText(g2, player.getName().toUpperCase() + "'S BAG", 960, py + 65, pw - 60, 34,
                new Color(255, 224, 150));
        drawText(g2, "Ingredients currently in the bag: " + player.getBag().getAvailableChips().size(),
                960, py + 112, pw - 70, 22, new Color(250, 240, 215));

        int row = 0;
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            int y = py + 175 + row * 48;
            drawText(g2, entry.getKey().replace('_', ' ') + "   x " + entry.getValue(),
                    960, y, pw - 100, 25, new Color(255, 235, 190));
            row++;
        }
        if (counts.isEmpty()) {
            drawText(g2, "The bag is empty.", 960, py + 210, pw - 80, 25, Color.WHITE);
        }
        drawSmallButton(g2, bagContentsCloseButton, "CLOSE", new Color(115, 72, 32));
        drawText(g2, "You can inspect bags before revealing this round's Fortune card.",
                960, py + ph - 28, pw - 70, 17, new Color(225, 205, 170));
    }

    private void drawGameOverOverlay(Graphics2D g2) {
        g2.setColor(new Color(18, 10, 4, 200));
        g2.fillRect(0, 0, ART_WIDTH, ART_HEIGHT);

        int px = 500, py = 200, pw = 920, ph = 660;
        g2.setColor(new Color(48, 27, 13, 245));
        g2.fillRoundRect(px, py, pw, ph, 30, 30);
        g2.setColor(new Color(235, 195, 115));
        g2.setStroke(new BasicStroke(4f));
        g2.drawRoundRect(px, py, pw, ph, 30, 30);
        g2.setStroke(new BasicStroke(1f));

        ArrayList<Player> winners = g.getWinners();
        String winnerNames = winners.stream().map(Player::getName)
                .collect(java.util.stream.Collectors.joining(" & "));
        drawText(g2, "THE BIGGEST QUACK OF QUEDLINBURG!", 960, py + 72, pw - 60, 34, new Color(255, 224, 150));
        drawText(g2, winnerNames.toUpperCase() + (winners.size() == 1 ? " WINS!" : " WIN!"),
                960, py + 130, pw - 60, 44, new Color(255, 245, 205));

        ArrayList<Player> players = g.getPlayers();
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            int total = p.getTotalScore() + p.getCurrentScore();
            String line = p.getName() + "  —  " + total + " VP   (Last Cauldron Space: " + p.getPot().getLastSpace() + ")";
            drawText(g2, line, 960, py + 220 + i * 65, pw - 100, 26,
                    winners.contains(p) ? new Color(255, 230, 140) : new Color(240, 230, 210));
        }

        if (scrollImage != null) {
            g2.drawImage(scrollImage, finalScoreboardButton.x, finalScoreboardButton.y,
                    finalScoreboardButton.width, finalScoreboardButton.height, null);
            g2.drawImage(scrollImage, newGameButton.x, newGameButton.y,
                    newGameButton.width, newGameButton.height, null);
        }
        drawText(g2, "VIEW FINAL SCOREBOARD",
                finalScoreboardButton.x + finalScoreboardButton.width / 2,
                finalScoreboardButton.y + 48, 350, 21, new Color(65, 34, 17));
        drawText(g2, "PLAY AGAIN", newGameButton.x + newGameButton.width / 2,
                newGameButton.y + 62, 300, 26, new Color(65, 34, 17));
    }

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

    private void drawFit(Graphics2D g2, BufferedImage img, Rectangle box) {
        if (img == null) return;
        int w = box.width;
        int h = w * img.getHeight() / img.getWidth();
        if (h > box.height) {
            h = box.height;
            w = h * img.getWidth() / img.getHeight();
        }
        g2.drawImage(img, box.x + (box.width - w) / 2, box.y + (box.height - h) / 2, w, h, null);
    }

    private Color playerColor(int i) {
        Color[] colors = {new Color(205, 55, 45), new Color(238, 177, 35),
                new Color(55, 105, 190), new Color(45, 160, 85)};
        return colors[i % colors.length];
    }

    private void drawSmallButton(Graphics2D g2, Rectangle b, String text, Color accent) {
        if (b == null || b.width <= 0 || b.height <= 0) return;
        int arc = Math.min(11, Math.max(6, b.height / 2));
        g2.setColor(new Color(20, 10, 4, 125));
        g2.fillRoundRect(b.x + 2, b.y + 3, b.width, b.height, arc, arc);
        Color top = blend(new Color(174, 119, 61), accent, 0.28f);
        Color bottom = blend(new Color(65, 34, 16), accent, 0.24f);
        g2.setPaint(new GradientPaint(b.x, b.y, top, b.x, b.y + b.height, bottom));
        g2.fillRoundRect(b.x, b.y, b.width, b.height, arc, arc);
        g2.setPaint(null);
        g2.setColor(new Color(255, 224, 158));
        g2.setStroke(new BasicStroke(2.4f));
        g2.drawRoundRect(b.x, b.y, b.width - 1, b.height - 1, arc, arc);
        g2.setStroke(new BasicStroke(1f));
        int textSize = b.height <= 24 ? 13 : b.height <= 30 ? 14 : 18;
        drawText(g2, text, b.x + b.width / 2, b.y + b.height / 2 + textSize / 3,
                b.width - 10, textSize, new Color(255, 250, 232));
    }

    private Color blend(Color base, Color tint, float amount) {
        float inverse = 1f - amount;
        return new Color(
                Math.min(255, Math.round(base.getRed() * inverse + tint.getRed() * amount)),
                Math.min(255, Math.round(base.getGreen() * inverse + tint.getGreen() * amount)),
                Math.min(255, Math.round(base.getBlue() * inverse + tint.getBlue() * amount)));
    }

    private void openShop() {
        if (shopOpened || !g.isEvaluationReadyForBuying()) return;
        shopOpened = true;
        repaint();
        QuacksRunner.showShop(
                g,
                g::getPlayerCoins,
                g::purchaseChipInShop,
                () -> {
                    shopOpened = false;
                    g.completeShoppingPhase();
                    repaint();
                }
        );
    }

    // ---------------------------------------------------------------- Input Handling
    private void handleMouseAction(MouseEvent e) {
        if (e.getButton() != MouseEvent.BUTTON1) return;
        requestFocusInWindow();
        if (getWidth() <= 0 || getHeight() <= 0) return;
        int x = e.getX() * ART_WIDTH / getWidth();
        int y = e.getY() * ART_HEIGHT / getHeight();
        setupBoxes();

        if (bagContentsOpen) {
            if (bagContentsCloseButton.contains(x, y)) {
                bagContentsOpen = false;
                bagContentsPlayer = -1;
            }
            repaint();
            return;
        }

        if (g.getPhase() == QuacksGame.Phase.END) {
            if (finalScoreboardButton.contains(x, y)) {
                showScoringTrackPanel(numPlayers);
            } else if (newGameButton.contains(x, y)) {
                QuacksRunner.showPlayers();
            }
            return;
        }

        QuacksGame.PromptType pt = g.getPromptType();
        int promptIdx = g.getPromptPlayerIndex();

        // Bag inspection must be checked before other phase/prompt handlers.
        // This keeps the bag clickable during round setup, before the Fortune card is revealed.
        if (g.getPhase() == QuacksGame.Phase.FORTUNE && g.getCurrentFortune() == null) {
            for (int i = 0; i < numPlayers; i++) {
                if (bagBox[i].contains(x, y)) {
                    bagContentsPlayer = i;
                    bagContentsOpen = true;
                    repaint();
                    return;
                }
            }
            if (fortune.contains(x, y) || scroll.contains(x, y)) {
                g.revealFortuneCard();
                repaint();
                return;
            }
        }

        if (pt == QuacksGame.PromptType.MODAL_CHOICE) {
            for (int i = 0; i < modalOptionBoxes.size(); i++) {
                if (modalOptionBoxes.get(i).contains(x, y)) {
                    g.selectModalOption(i);
                    repaint();
                    return;
                }
            }
            return;
        }

        if (g.isEvaluationReadyForBuying() && !shopOpened && goToShopButton.contains(x, y)) {
            openShop();
        } else if (pt == QuacksGame.PromptType.WELL_STIRRED || pt == QuacksGame.PromptType.FLASK) {
            if (flaskYesBox[promptIdx].contains(x, y)) g.respondToDrawPrompt(promptIdx, true);
            else if (flaskNoBox[promptIdx].contains(x, y)) g.respondToDrawPrompt(promptIdx, false);
        } else if (pt == QuacksGame.PromptType.SECOND_CHANCE) {
            if (secondChanceYesBox[promptIdx].contains(x, y)) g.respondToDrawPrompt(promptIdx, true);
            else if (secondChanceNoBox[promptIdx].contains(x, y)) g.respondToDrawPrompt(promptIdx, false);
        } else if (pt == QuacksGame.PromptType.SAVED_RED_CHIP) {
            if (savedRedPlaceBox[promptIdx].contains(x, y)) g.respondToSavedRedChip(promptIdx, true);
            else if (savedRedKeepBox[promptIdx].contains(x, y)) g.respondToSavedRedChip(promptIdx, false);
        } else if (pt == QuacksGame.PromptType.REFILL_OR_TRADE) {
            if (g.allRefillsDone() && rubyContinueButton.contains(x, y)) {
                g.startNewRound();
            }
            for (int i = 0; i < numPlayers; i++) {
                if (g.isRefillDone(i)) continue;
                if (g.getRound() != 9 && dropletSpendBox[i].contains(x, y) && g.getPlayers().get(i).getDropletPos() < 53)
                    g.handleRefillOrTradeChoice(i, 0);
                else if (g.getRound() != 9 && flaskSpendBox[i].contains(x, y) && !g.getPlayers().get(i).isFlaskFull())
                    g.handleRefillOrTradeChoice(i, 1);
                else if (g.getRound() == 9 && vpSpendBox[i].contains(x, y))
                    g.handleRefillOrTradeChoice(i, 3);
                else if (skipRubyBox[i].contains(x, y))
                    g.handleRefillOrTradeChoice(i, 2);
            }
        } else if (pt == QuacksGame.PromptType.EXPLOSION_REWARD) {
            if (keepVPBox[promptIdx].contains(x, y)) g.chooseExplosionReward(promptIdx, true);
            else if (keepCoinsBox[promptIdx].contains(x, y)) g.chooseExplosionReward(promptIdx, false);
        } else if (instruction.contains(x, y)) {
            showInstructionsPanel(true);
        } else if (scoreboard.contains(x, y)) {
            showScoringTrackPanel(numPlayers);
        } else if ((fortune.contains(x, y) || scroll.contains(x, y)) && g.getPhase() == QuacksGame.Phase.FORTUNE) {
            g.revealFortuneCard();
        } else if (g.getPhase() == QuacksGame.Phase.POTION) {
            for (int i = 0; i < numPlayers; i++) {
                if (drawBox[i].contains(x, y) && g.canPlayerDraw(i)) g.requestDrawChip(i);
                else if (stopBox[i].contains(x, y) && g.canPlayerStop(i)) g.requestStopPlayer(i);
            }
        }
        repaint();
    }

    @Override
    public void keyPressed(KeyEvent e) {
        QuacksGame.PromptType pt = g.getPromptType();
        if (pt == QuacksGame.PromptType.MODAL_CHOICE || g.getPhase() == QuacksGame.Phase.END) return;

        for (int i = 0; i < numPlayers; i++) {
            if (e.getKeyCode() == DRAW_KEYS[i]) {
                if (pt == QuacksGame.PromptType.FLASK || pt == QuacksGame.PromptType.WELL_STIRRED || pt == QuacksGame.PromptType.SECOND_CHANCE)
                    g.respondToDrawPrompt(i, true);
                else if (pt == QuacksGame.PromptType.SAVED_RED_CHIP)
                    g.respondToSavedRedChip(i, true);
                else if (pt == QuacksGame.PromptType.EXPLOSION_REWARD)
                    g.chooseExplosionReward(i, true);
                else if (pt == QuacksGame.PromptType.REFILL_OR_TRADE)
                    g.handleRefillOrTradeChoice(i, 0);
                else if (g.canPlayerDraw(i))
                    g.requestDrawChip(i);
            } else if (e.getKeyCode() == STOP_KEYS[i]) {
                if (pt == QuacksGame.PromptType.FLASK || pt == QuacksGame.PromptType.WELL_STIRRED || pt == QuacksGame.PromptType.SECOND_CHANCE)
                    g.respondToDrawPrompt(i, false);
                else if (pt == QuacksGame.PromptType.SAVED_RED_CHIP)
                    g.respondToSavedRedChip(i, false);
                else if (pt == QuacksGame.PromptType.EXPLOSION_REWARD)
                    g.chooseExplosionReward(i, false);
                else if (pt == QuacksGame.PromptType.REFILL_OR_TRADE)
                    g.handleRefillOrTradeChoice(i, 2);
                else if (g.canPlayerStop(i))
                    g.requestStopPlayer(i);
            }
        }
        repaint();
    }

    @Override public void keyTyped(KeyEvent e) {}
    @Override public void keyReleased(KeyEvent e) {}
    @Override public void mouseClicked(MouseEvent e) {}
    @Override public void mousePressed(MouseEvent e) { handleMouseAction(e); }
    @Override public void mouseReleased(MouseEvent e) {}
    @Override public void mouseEntered(MouseEvent e) {}
    @Override public void mouseExited(MouseEvent e) {}
}
