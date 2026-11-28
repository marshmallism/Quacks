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
    private static final int[] STATS_X = {363, 1589, 345, 1688};   // center of the coins/ruby/vp text
    private static final int[] STATS_Y = {572, 578, 994, 994};     // bottom of that text
    private static final String[] COLORS = {"red", "gold", "blue", "green"};
    // each player gets a draw key and a stop key
    private static final int[] DRAW_KEYS = {KeyEvent.VK_Q, KeyEvent.VK_P, KeyEvent.VK_Z, KeyEvent.VK_N};
    private static final int[] STOP_KEYS = {KeyEvent.VK_A, KeyEvent.VK_L, KeyEvent.VK_X, KeyEvent.VK_M};

    // boxes you can click (x, y, width, height)
    Rectangle instruction = new Rectangle(650, 19, 281, 100);
    Rectangle scoreboard = new Rectangle(985, 19, 280, 100);
    Rectangle fortune = new Rectangle(807, 778, 116, 191);       // the deck, face down
    Rectangle shownCard = new Rectangle(1000, 781, 132, 188);    // the spot where the card shows up
    Rectangle scroll = new Rectangle(840, 962, 281, 118);        // the scroll under the cards
    Rectangle[] options = new Rectangle[16];

    // books in the middle, left column first then right column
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
    BufferedImage fortuneBack, scrollImage;
    BufferedImage[] droplets = new BufferedImage[4];
    ArrayList<BufferedImage> books = new ArrayList<>();
    HashMap<String, BufferedImage> chipImages = new HashMap<>();
    // which gameImages spot has each players flask (red, yellow, blue, green)
    int[] flaskIndex = {4, 6, 1, 3};
    Font font = new Font("Georgia", Font.BOLD, 20);
    int numPlayers;

    public GameScreenPanel(int numPlayers, int set) {
        this.numPlayers = numPlayers;
        g = new QuacksGame(numPlayers, set);
        diceImages = new BufferedImage[5];
        gameImages = new BufferedImage[8];
        try {
            diceImages[0] = ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/Dice/2VPDice.png")));
            diceImages[1] = ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/Dice/DropletForwardDice.png")));
            diceImages[2] = ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/Dice/PumpkinDice.png")));
            diceImages[3] = ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/Dice/RubyDice.png")));
            diceImages[4] = ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/Dice/VictoryPointDice.png")));
            bg = ImageIO.read(Objects.requireNonNull(GameScreenPanel.class.getResource("/Background/GameScreen.png")));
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
            }

            // the pictures have blank see through edges so cut those off
            for (int i = 0; i < 7; i++) {
                gameImages[i] = trim(gameImages[i]);
            }
            fortuneBack = trim(fortuneBack);

            // which books show up depends on the set and how many players
            String black = numPlayers == 2 ? "2players" : "3plus_players";
            books.add(readBook("orange_pumpkin_all-sets"));
            books.add(readBook("blue_crowskull_set" + set));
            books.add(readBook("red_toadstool_set" + set));
            books.add(readBook("black_hawkmoth_" + black));
            books.add(readBook("green_spider_set" + set));

        } catch (Exception e) {
            e.printStackTrace();
        }
        this.addMouseListener(this);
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

        int move = n == 2 ? 200 : 0;      // with 2 players the cauldrons go lower, middle of the sides
        int bw = 106;                      // bag size (bag pic is 368x418 after trimming)
        int bh = 121;
        for (int i = 0; i < n; i++) {
            cauldronBox[i] = new Rectangle(SLOT_X[i], SLOT_Y[i] + move, CAULDRON_W, CAULDRON_H);
            bagBox[i] = new Rectangle(BAG_X[i], BAG_Y[i] + move, bw, bh);
            // the DRAW and STOP buttons are already on the bag picture
            drawBox[i] = new Rectangle(bagBox[i].x + 56 * bw / 368, bagBox[i].y + 206 * bh / 418, 250 * bw / 368, 78 * bh / 418);
            stopBox[i] = new Rectangle(bagBox[i].x + 56 * bw / 368, bagBox[i].y + 309 * bh / 418, 250 * bw / 368, 78 * bh / 418);
            // flask goes on the plate at the bottom right, it also covers the jar thats in the cauldron picture
            BufferedImage flask = gameImages[flaskIndex[i]];
            int fh = 165;
            int fw = fh * flask.getWidth() / flask.getHeight();
            flaskBox[i] = new Rectangle(SLOT_X[i] + 418 - fw / 2, SLOT_Y[i] + move + 312 - fh, fw, fh);
            statsX[i] = STATS_X[i];
            statsY[i] = STATS_Y[i] + move;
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
    }

    // round box on the top left and the wood plank with instruction + scoreboard
    private void drawTop(Graphics2D g2) {
        // round box
        g2.setPaint(new GradientPaint(0, 42, new Color(98, 54, 26), 0, 105, new Color(66, 35, 15)));
        g2.fillRoundRect(82, 42, 205, 63, 18, 18);
        g2.setPaint(null);
        g2.setStroke(new BasicStroke(2));
        g2.setColor(new Color(207, 168, 84));
        g2.drawRoundRect(82, 42, 205, 63, 18, 18);
        g2.setStroke(new BasicStroke(1));
        drawText(g2, "ROUND " + Math.min(g.getRound(), 9) + " / 9", 184, 72, 160, 30, new Color(248, 228, 170));
        drawText(g2, "Fortune Teller Event", 184, 94, 137, 15, new Color(238, 218, 168));

        // wood plank
        int[] px = {592, 1335, 1335, 1322, 612, 590};
        int[] py = {-5, -5, 134, 147, 147, 136};
        Polygon plank = new Polygon(px, py, px.length);
        g2.setPaint(new GradientPaint(0, 0, new Color(142, 80, 60), 0, 147, new Color(112, 58, 44)));
        g2.fill(plank);
        Shape oldClip = g2.getClip();
        g2.clip(plank);
        Random r = new Random(7);                       // seeded so the wood looks the same every time
        for (int i = 0; i < 60; i++) {
            int x = 560 + r.nextInt(780);
            int y = r.nextInt(150);
            int len = 150 + r.nextInt(400);
            g2.setStroke(new BasicStroke(1 + r.nextInt(4)));
            g2.setColor(r.nextBoolean() ? new Color(84, 38, 30, 130) : new Color(168, 100, 80, 80));
            g2.draw(new java.awt.geom.QuadCurve2D.Double(x, y, x + len / 2, y + r.nextInt(15) - 7, x + len, y + r.nextInt(7) - 3));
        }
        g2.setColor(new Color(52, 24, 20));              // dark edge on the bottom
        g2.fillRect(580, 138, 770, 10);
        g2.setClip(oldClip);
        g2.setStroke(new BasicStroke(1));

        drawParchment(g2, instruction, "INSTRUCTION", 160);
        drawParchment(g2, scoreboard, "SCOREBOARD", 155);
    }

    // a ripped piece of paper with text on it
    private void drawParchment(Graphics2D g2, Rectangle b, String text, int textWidth) {
        Random r = new Random(b.x);
        ArrayList<Point> pts = new ArrayList<>();
        for (int x = b.x; x < b.x + b.width; x += 14)
            pts.add(new Point(x, b.y + r.nextInt(4)));
        for (int y = b.y; y < b.y + b.height; y += 14)
            pts.add(new Point(b.x + b.width - r.nextInt(4), y));
        for (int x = b.x + b.width; x > b.x; x -= 14)
            pts.add(new Point(x, b.y + b.height - r.nextInt(4)));
        for (int y = b.y + b.height; y > b.y; y -= 14)
            pts.add(new Point(b.x + r.nextInt(4), y));
        Polygon paper = new Polygon();
        for (Point p : pts)
            paper.addPoint(p.x, p.y);
        g2.setPaint(new GradientPaint(0, b.y, new Color(242, 224, 180), 0, b.y + b.height, new Color(222, 196, 144)));
        g2.fill(paper);
        g2.setPaint(null);
        g2.setStroke(new BasicStroke(3));
        g2.setColor(new Color(200, 170, 118));
        g2.draw(paper);
        g2.setStroke(new BasicStroke(1));
        drawText(g2, text, b.x + b.width / 2, b.y + b.height / 2 + 15, textWidth, 42, new Color(35, 22, 10));
    }

    private void drawBooks(Graphics2D g2) {
        for (int i = 0; i < books.size(); i++) {
            drawFit(g2, books.get(i), bookBox[i]);
        }
    }

    public void drawPlayers(Graphics2D g2) {
        ArrayList<Player> players = g.getPlayers();
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            Rectangle c = cauldronBox[i];
            g2.drawImage(gameImages[7], c.x, c.y, c.width, c.height, null);

            // droplet goes on the start space, then the chips we drew
            int size = c.width * 65 / 1000;
            int drop = Math.max(0, Math.min(53, p.getDropletPos()));
            g2.drawImage(droplets[i], c.x + SPACES[drop][0] * c.width / 771 - size * 6 / 10, c.y + SPACES[drop][1] * c.height / 467 - size * 6 / 10, size * 12 / 10, size * 12 / 10, null);
            for (PlacedChip pc : p.getPot().getPlacedChips()) {
                int pos = Math.max(0, Math.min(53, pc.getPosition()));
                int x = c.x + SPACES[pos][0] * c.width / 771;
                int y = c.y + SPACES[pos][1] * c.height / 467;
                BufferedImage chip = chipImage(pc.getChip());
                if (chip != null) {
                    g2.drawImage(chip, x - size / 2, y - size / 2, size, size, null);
                }
            }

            // flask and bag (draw/stop buttons are part of the bag pic)
            BufferedImage flask = gameImages[flaskIndex[i]];
            if (!p.isFlaskFull())
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
            g2.drawImage(flask, flaskBox[i].x, flaskBox[i].y, flaskBox[i].width, flaskBox[i].height, null);
            g2.setComposite(AlphaComposite.SrcOver);
            g2.drawImage(gameImages[0], bagBox[i].x, bagBox[i].y, bagBox[i].width, bagBox[i].height, null);

            // grey out draw/stop if you cant use them right now
            g2.setColor(new Color(35, 25, 15, 130));
            if (!canDraw(p))
                g2.fillRoundRect(drawBox[i].x, drawBox[i].y, drawBox[i].width, drawBox[i].height, 8, 8);
            if (!canStop(p))
                g2.fillRoundRect(stopBox[i].x, stopBox[i].y, stopBox[i].width, stopBox[i].height, 8, 8);

            // little reminder of the keys under the bag
            drawText(g2, KeyEvent.getKeyText(DRAW_KEYS[i]) + " = draw   " + KeyEvent.getKeyText(STOP_KEYS[i]) + " = stop",
                    bagBox[i].x + bagBox[i].width / 2, bagBox[i].y + bagBox[i].height + 24, 120, 18, new Color(58, 34, 14));

            // the explosion pic already says potion exploded so no text needed
            if (p.isExploded() || p.getPot().isExploded()) {
                BufferedImage boom = gameImages[2];
                int ew = c.width * 89 / 100;
                int eh = ew * 3 / 4;
                g2.drawImage(boom, Math.min(c.x + c.width * 7 / 100, ART_WIDTH - 30 - ew), Math.max(0, c.y - eh * 55 / 100), ew, eh, null);
            }

            // coins, rubies and vp under the cauldron
            int coins = 0;
            try {
                ArrayList<PlacedChip> placed = p.getPot().getPlacedChips();
                int last = placed.isEmpty() ? p.getPot().getStartSpace() : placed.get(placed.size() - 1).getPosition();
                coins = Potion.getCoinsForSpace(Math.min(53, last + 1));
            } catch (Exception e) {
                coins = 0;
            }
            String text = "COINS:" + coins + " RUBY:" + p.getRubies() + " VP:" + p.getTotalScore();
            drawText(g2, text, statsX[i], statsY[i], 310 * text.length() / 19, 28, new Color(20, 12, 5));
        }
    }

    // the deck, the card that got flipped and the scroll under them
    private void drawFortune(Graphics2D g2) {
        drawFit(g2, fortuneBack, fortune);
        FortuneCard card = g.getCurrentFortune();
        if (card != null)
            drawFit(g2, card.getImage(), shownCard);
        g2.drawImage(scrollImage, scroll.x, scroll.y, scroll.width, scroll.height, null);
        drawText(g2, "CLICK CARD", 980, 1022, 137, 36, new Color(35, 22, 10));
        drawText(g2, "TO REVEAL FORTUNE", 980, 1049, 193, 27, new Color(35, 22, 10));
    }

    // ---- little drawing helpers
    // writes text centered on x, bottom at y, squished or stretched to fit the width
    private void drawText(Graphics2D g2, String text, int x, int y, int width, int size, Color color) {
        Font f = font.deriveFont((float) size);
        double sx = (double) width / getFontMetrics(f).stringWidth(text);
        g2.setFont(f.deriveFont(java.awt.geom.AffineTransform.getScaleInstance(sx, 1)));
        g2.setColor(color);
        g2.drawString(text, x - g2.getFontMetrics().stringWidth(text) / 2, y);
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
    private boolean isOut(Player p) {
        return p.isStopped() || p.isExploded() || p.getPot().isExploded();
    }
    private boolean roundRunning() {
        return g.getPhase() == QuacksGame.Phase.FORTUNE || g.getPhase() == QuacksGame.Phase.POTION;
    }
    private boolean canDraw(Player p) {
        return roundRunning() && !isOut(p) && p.getBagSize() > 0;
    }
    private boolean canStop(Player p) {
        return roundRunning() && !isOut(p);
    }

    // ---------------------------------------------------------------- game actions
    // pulls the next chip out of the bag and puts it in the cauldron
    private void drawChip(Player p, int index) {
        g.setPhase(QuacksGame.Phase.POTION);
        Chip c = p.getBag().draw();
        if (c == null)
            return;
        g.handleDraw(index, c);
        checkAllDone();
    }

    private void stopPlayer(Player p) {
        p.stopDrawing();
        checkAllDone();
    }

    // if everyone stopped or blew up then brewing is done
    private void checkAllDone() {
        if (g.allPlayersDone())
            g.setPhase(QuacksGame.Phase.EVALUATION);
    }

    public void prompt(String prompt, String[] options) {

    }

    // ---------------------------------------------------------------- mouse and keys
    @Override
    public void mouseClicked(MouseEvent e) {
        if (e.getButton()!=MouseEvent.BUTTON1)
            return;
        requestFocusInWindow();
        // change the click into 1920x1080 numbers
        int x = e.getX() * ART_WIDTH / getWidth();
        int y = e.getY() * ART_HEIGHT / getHeight();
        setupBoxes();
        ArrayList<Player> players = g.getPlayers();

        if (instruction.contains(x, y)) {
            showInstructionsPanel(true);
        } else if (scoreboard.contains(x, y)) {
            showScoringTrackPanel();
        } else if ((fortune.contains(x, y) || scroll.contains(x, y)) && g.getCurrentFortune() == null) {
            g.drawFortune();
        } else {
            for (int i = 0; i < players.size(); i++) {
                Player p = players.get(i);
                if (drawBox[i].contains(x, y) && canDraw(p))
                    drawChip(p, i);
                else if (stopBox[i].contains(x, y) && canStop(p))
                    stopPlayer(p);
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
        ArrayList<Player> players = g.getPlayers();
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            if (e.getKeyCode() == DRAW_KEYS[i] && canDraw(p))
                drawChip(p, i);
            else if (e.getKeyCode() == STOP_KEYS[i] && canStop(p))
                stopPlayer(p);
        }
        repaint();
    }

    @Override
    public void keyReleased(KeyEvent e) {

    }

    @Override
    public void mousePressed(MouseEvent e) {

    }

    @Override
    public void mouseReleased(MouseEvent e) {

    }

    @Override
    public void mouseEntered(MouseEvent e) {

    }

    @Override
    public void mouseExited(MouseEvent e) {

    }

}