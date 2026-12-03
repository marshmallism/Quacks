package front;

import back.*;
import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.*;

/** Ingredient-book shopping screen. Uses the same artwork and visual style as GameScreenPanel. */
public class ShopPanel extends JPanel implements KeyListener, MouseListener {
    private static final int ART_WIDTH = 1920;
    private static final int ART_HEIGHT = 1080;

    private final QuacksGame game;
    private final CoinReader coinReader;
    private final PurchaseHandler purchaseHandler;
    private final Runnable afterShop;
    private final ArrayList<Player> players;
    private final IngredientsAndRubies supply;

    private Player selectedPlayer;
    private ChipColor selectedColor;
    private final HashMap<Player, Integer> purchases = new HashMap<>();
    private final HashMap<Player, HashSet<ChipColor>> boughtColors = new HashMap<>();
    private final HashSet<Player> finishedPlayers = new HashSet<>();

    private final ChipColor[] bookColors = {
            ChipColor.ORANGE, ChipColor.GREEN, ChipColor.BLUE, ChipColor.RED,
            ChipColor.BLACK, ChipColor.YELLOW, ChipColor.PURPLE
    };
    // O is a direct one-key purchase. Other books select first, then use 1, 2, or 4.
    private final char[] bookKeys = {'O', 'G', 'C', 'T', 'H', 'M', 'P'};
    private final String[] bookNames;
    private final BufferedImage[] bookImages = new BufferedImage[7];
    private BufferedImage background;
    private BufferedImage scrollImage;
    private final Rectangle[] bookAreas = new Rectangle[7];
    private final Rectangle[] playerAreas;
    private Rectangle finishButton;

    private String message = "Click a player, then choose an ingredient book.";
    private boolean shopFinished;

    public interface CoinReader { int getCoins(Player p); }
    public interface PurchaseHandler { boolean purchase(Player p, ChipColor color, int value); }

    public ShopPanel(QuacksGame game, CoinReader coinReader,
                     PurchaseHandler purchaseHandler, Runnable afterShop) {
        this.game = Objects.requireNonNull(game);
        this.coinReader = Objects.requireNonNull(coinReader);
        this.purchaseHandler = Objects.requireNonNull(purchaseHandler);
        this.afterShop = afterShop;
        this.players = game.getPlayers();
        this.supply = game.getSupply();
        this.playerAreas = new Rectangle[players.size()];

        String blackBook = players.size() == 2 ? "2players" : "3plus_players";
        bookNames = new String[]{
                "book_orange_pumpkin_all-sets.png",
                "book_green_spider_set" + game.getSet() + ".png",
                "book_blue_crowskull_set" + game.getSet() + ".png",
                "book_red_toadstool_set" + game.getSet() + ".png",
                "book_black_hawkmoth_" + blackBook + ".png",
                "book_yellow_mandrake_set" + game.getSet() + ".png",
                "book_purple_ghostsbreath_set" + game.getSet() + ".png"
        };
        for (Player p : players) {
            purchases.put(p, 0);
            boughtColors.put(p, new HashSet<>());
            if (coinReader.getCoins(p) <= 0) {
                finishedPlayers.add(p);
            }
        }
        loadImages();
        setFocusable(true);
        addKeyListener(this);
        addMouseListener(this);

        if (finishedPlayers.size() == players.size()) {
            SwingUtilities.invokeLater(this::finishShop);
        }
    }

    private void loadImages() {
        try {
            background = ImageIO.read(Objects.requireNonNull(
                    ShopPanel.class.getResource("/Background/GameScreen.png")));
            scrollImage = ImageIO.read(Objects.requireNonNull(
                    ShopPanel.class.getResource("/Background/Scroll.png")));
        } catch (Exception e) {
            System.err.println("Could not load ShopPanel background artwork: " + e.getMessage());
        }
        for (int i = 0; i < bookNames.length; i++) {
            if ((bookColors[i] == ChipColor.YELLOW && game.getRound() < 2)
                    || (bookColors[i] == ChipColor.PURPLE && game.getRound() < 3)) continue;
            try {
                bookImages[i] = ImageIO.read(Objects.requireNonNull(
                        ShopPanel.class.getResource("/Sets/" + bookNames[i])));
            } catch (Exception e) {
                System.err.println("Could not load ingredient book: " + bookNames[i]);
            }
        }
    }

    @Override
    protected void paintComponent(Graphics gr) {
        super.paintComponent(gr);
        Graphics2D g = (Graphics2D) gr.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        if (background != null) g.drawImage(background, 0, 0, getWidth(), getHeight(), null);
        else {
            g.setColor(new Color(225, 207, 174));
            g.fillRect(0, 0, getWidth(), getHeight());
        }
        g.scale(getWidth() / (double) ART_WIDTH, getHeight() / (double) ART_HEIGHT);
        drawHeader(g);
        drawBooks(g);
        drawPlayers(g);
        drawFooter(g);
        g.dispose();
    }

    private void drawHeader(Graphics2D g) {
        // Dark ink matches the labels already used throughout the game screen.
        drawText(g, "INGREDIENT SHOP", 960, 76, 650, 46, new Color(54, 27, 13));
        drawText(g, "Choose a player, then select a book with its key or click it.",
                735, 124, 1190, 23, new Color(72, 43, 25));
        drawText(g, "ORANGE: press O or click the Pumpkin book to buy its value-1 chip.",
                735, 154, 1190, 19, new Color(72, 43, 25));
    }

    private void drawBooks(Graphics2D g) {
        // The ingredient-book artwork floats directly over the game background.
        // No opaque card or translucent rectangle is painted behind any book.
        int startX = 28, startY = 185;
        int cellW = 445, cellH = 245, gapX = 12, gapY = 20;
        int shown = 0;
        for (int i = 0; i < bookColors.length; i++) {
            ChipColor color = bookColors[i];
            if (color == ChipColor.YELLOW && game.getRound() < 2) continue;
            if (color == ChipColor.PURPLE && game.getRound() < 3) continue;
            int col = shown % 3;
            int row = shown / 3;
            int x = startX + col * (cellW + gapX);
            int y = startY + row * (cellH + gapY);
            Rectangle area = new Rectangle(x, y, cellW, cellH);
            bookAreas[i] = area;

            BufferedImage image = bookImages[i];
            int imageX = x + 20, imageY = y + 4, imageW = cellW - 40, imageH = 196;
            if (image != null) {
                double scale = Math.min(imageW / (double) image.getWidth(), imageH / (double) image.getHeight());
                int w = (int) Math.round(image.getWidth() * scale);
                int h = (int) Math.round(image.getHeight() * scale);
                int drawX = x + (cellW - w) / 2;
                int drawY = imageY + (imageH - h) / 2;

                // A restrained warm outline highlights the selected book without a box behind it.
                if (selectedColor == color) {
                    g.setColor(new Color(255, 211, 105, 210));
                    g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.drawRoundRect(drawX - 5, drawY - 5, w + 10, h + 10, 24, 24);
                    g.setStroke(new BasicStroke(1f));
                }
                g.drawImage(image, drawX, drawY, w, h, null);
            } else {
                drawText(g, color.name(), x + cellW / 2, y + 112, cellW - 20, 26,
                        new Color(54, 27, 13));
            }

            String hint = color == ChipColor.ORANGE
                    ? "O  •  BUY PUMPKIN 1"
                    : bookKeys[i] + "  •  THEN 1 / 2 / 4";
            drawText(g, hint, x + cellW / 2, y + 226, cellW - 18, 19,
                    selectedColor == color ? new Color(111, 57, 17) : new Color(67, 37, 19));
            shown++;
        }
    }

    private void drawPlayers(Graphics2D g) {
        int x = 1460, y = 202, w = 420, h = 150, gap = 18;
        drawText(g, "PLAYERS", x + w / 2, y - 34, w - 20, 29, new Color(54, 27, 13));
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            int py = y + i * (h + gap);
            playerAreas[i] = new Rectangle(x, py, w, h);

            // Parchment-style selectable player tabs; no heavy dark container.
            Color fill = p == selectedPlayer ? new Color(255, 226, 158)
                    : finishedPlayers.contains(p) ? new Color(202, 211, 174)
                    : new Color(239, 220, 184);
            g.setColor(new Color(42, 24, 13, 55));
            g.fillRoundRect(x + 4, py + 5, w, h, 25, 25);
            g.setColor(fill);
            g.fillRoundRect(x, py, w, h, 25, 25);
            g.setColor(p == selectedPlayer ? new Color(151, 91, 27) : new Color(111, 69, 39));
            g.setStroke(new BasicStroke(p == selectedPlayer ? 4f : 2f));
            g.drawRoundRect(x, py, w, h, 25, 25);
            g.setStroke(new BasicStroke(1f));

            g.setColor(playerColor(i));
            g.fillOval(x + 20, py + 39, 65, 65);
            g.setColor(new Color(54, 32, 17));
            g.setStroke(new BasicStroke(2f));
            g.drawOval(x + 20, py + 39, 65, 65);
            g.setStroke(new BasicStroke(1f));
            drawText(g, p.getName(), x + 245, py + 48, 265, 25, new Color(54, 27, 13));
            drawText(g, "Coins  " + coinReader.getCoins(p), x + 160, py + 88, 145, 21,
                    new Color(65, 39, 22));
            drawText(g, "Bought  " + purchases.get(p) + "/2", x + 330, py + 88, 145, 21,
                    new Color(65, 39, 22));
            if (finishedPlayers.contains(p))
                drawText(g, "SHOPPING COMPLETE", x + 245, py + 126, 300, 17,
                        new Color(49, 91, 42));
            else if (p == selectedPlayer)
                drawText(g, "SELECTED", x + 245, py + 126, 180, 17,
                        new Color(125, 72, 22));
        }
    }

    private void drawFooter(Graphics2D g) {
        // Keep status text on the natural background and use the existing scroll
        // illustration as the only prominent action button.
        drawText(g, message, 720, 1007, 1370, 22, new Color(54, 27, 13));
        finishButton = new Rectangle(1510, 895, 340, 112);
        if (scrollImage != null) {
            g.drawImage(scrollImage, finishButton.x, finishButton.y,
                    finishButton.width, finishButton.height, null);
        } else {
            g.setColor(new Color(226, 194, 139));
            g.fillRoundRect(finishButton.x, finishButton.y, finishButton.width,
                    finishButton.height, 35, 35);
            g.setColor(new Color(111, 69, 39));
            g.drawRoundRect(finishButton.x, finishButton.y, finishButton.width,
                    finishButton.height, 35, 35);
        }
        drawText(g, "FINISH SHOPPING", finishButton.x + finishButton.width / 2,
                finishButton.y + 65, finishButton.width - 65, 23, new Color(65, 34, 17));
    }

    private void drawText(Graphics2D g, String text, int centerX, int baselineY,
                          int maxWidth, int size, Color color) {
        g.setFont(new Font("Georgia", Font.BOLD, size));
        FontMetrics fm = g.getFontMetrics();
        while (fm.stringWidth(text) > maxWidth && size > 11) {
            size--;
            g.setFont(new Font("Georgia", Font.BOLD, size));
            fm = g.getFontMetrics();
        }
        g.setColor(color);
        g.drawString(text, centerX - fm.stringWidth(text) / 2, baselineY);
    }

    private Color playerColor(int i) {
        Color[] colors = {new Color(205, 55, 45), new Color(238, 177, 35),
                new Color(55, 105, 190), new Color(45, 160, 85)};
        return colors[i % colors.length];
    }

    private void selectPlayer(Player p) {
        if (finishedPlayers.contains(p)) {
            message = p.getName() + " has already finished shopping.";
        } else {
            selectedPlayer = p;
            selectedColor = null;
            message = p.getName() + " selected. Choose a book using its keyboard key.";
        }
        repaint();
    }

    private void selectColor(ChipColor color) {
        if (selectedPlayer == null) {
            message = "Select a player first.";
            repaint();
            return;
        }
        if (purchases.get(selectedPlayer) >= 2) {
            message = "This player has already bought 2 chips.";
            repaint();
            return;
        }
        if (boughtColors.get(selectedPlayer).contains(color)) {
            message = "You already bought a chip of that color.";
            repaint();
            return;
        }
        if ((color == ChipColor.YELLOW && game.getRound() < 2)
                || (color == ChipColor.PURPLE && game.getRound() < 3)) {
            message = "That ingredient book is not unlocked yet.";
            repaint();
            return;
        }
        selectedColor = color;
        message = color + " book selected. Press 1, 2, or 4.";
        repaint();
    }

    private void buyChip(ChipColor color, int value) {
        if (selectedPlayer == null) {
            message = "Select a player first.";
            repaint();
            return;
        }
        if (finishedPlayers.contains(selectedPlayer)) {
            message = "This player has finished shopping.";
            repaint();
            return;
        }
        if (purchases.get(selectedPlayer) >= 2) {
            message = "Maximum of 2 purchases per player.";
            repaint();
            return;
        }
        if (boughtColors.get(selectedPlayer).contains(color)) {
            message = "You can only buy one chip of each color.";
            repaint();
            return;
        }
        int cost = supply.getCost(color, value);
        if (cost < 0) {
            message = "That value is not offered in this ingredient book. Use 1, 2, or 4 as shown.";
            repaint();
            return;
        }
        if (supply.getRemaining(color, value) <= 0) {
            message = "That chip is sold out.";
            repaint();
            return;
        }
        if (coinReader.getCoins(selectedPlayer) < cost) {
            message = "Not enough coins. This chip costs " + cost + ".";
            repaint();
            return;
        }
        if (purchaseHandler.purchase(selectedPlayer, color, value)) {
            int newPurchases = purchases.get(selectedPlayer) + 1;
            purchases.put(selectedPlayer, newPurchases);
            boughtColors.get(selectedPlayer).add(color);
            selectedColor = null;

            if (coinReader.getCoins(selectedPlayer) <= 0 || newPurchases >= 2) {
                String name = selectedPlayer.getName();
                finishedPlayers.add(selectedPlayer);
                selectedPlayer = null;
                message = name + " bought " + color + " " + value + " and finished shopping.";
                repaint();
                if (finishedPlayers.size() == players.size()) {
                    finishShop();
                }
                return;
            }

            message = selectedPlayer.getName() + " bought " + color + " " + value + ".";
        } else {
            message = "Purchase could not be completed.";
        }
        repaint();
    }

    private void finishPlayer() {
        if (selectedPlayer == null) {
            message = "Select the player who is finishing shopping.";
            repaint();
            return;
        }
        finishedPlayers.add(selectedPlayer);
        message = selectedPlayer.getName() + " finished shopping.";
        selectedPlayer = null;
        selectedColor = null;
        repaint();
        if (finishedPlayers.size() == players.size()) finishShop();
    }

    private void finishShop() {
        if (shopFinished) return;
        shopFinished = true;
        if (afterShop != null) afterShop.run();
    }

    @Override public void keyTyped(KeyEvent e) {
        if (shopFinished) return;
        char key = Character.toUpperCase(e.getKeyChar());
        switch (key) {
            case 'O' -> buyChip(ChipColor.ORANGE, 1); // Orange has one chip: O buys it immediately.
            case 'G' -> selectColor(ChipColor.GREEN);
            case 'C' -> selectColor(ChipColor.BLUE);
            case 'T' -> selectColor(ChipColor.RED);
            case 'H' -> selectColor(ChipColor.BLACK);
            case 'M' -> selectColor(ChipColor.YELLOW);
            case 'P' -> selectColor(ChipColor.PURPLE);
            case '1' -> { if (selectedColor != null) buyChip(selectedColor, 1); }
            case '2' -> { if (selectedColor != null) buyChip(selectedColor, 2); }
            case '4' -> { if (selectedColor != null) buyChip(selectedColor, 4); }
        }
    }

    @Override public void keyPressed(KeyEvent e) {
        if (!shopFinished && e.getKeyCode() == KeyEvent.VK_ENTER) finishPlayer();
    }
    @Override public void mouseClicked(MouseEvent e) {
        if (shopFinished || e.getButton() != MouseEvent.BUTTON1) return;
        requestFocusInWindow();
        int x = e.getX() * ART_WIDTH / Math.max(1, getWidth());
        int y = e.getY() * ART_HEIGHT / Math.max(1, getHeight());
        for (int i = 0; i < playerAreas.length; i++) {
            if (playerAreas[i] != null && playerAreas[i].contains(x, y)) {
                selectPlayer(players.get(i));
                return;
            }
        }
        for (int i = 0; i < bookAreas.length; i++) {
            if (bookAreas[i] != null && bookAreas[i].contains(x, y)) {
                ChipColor color = bookColors[i];
                if (color == ChipColor.ORANGE) buyChip(ChipColor.ORANGE, 1);
                else selectColor(color);
                return;
            }
        }
        if (finishButton != null && finishButton.contains(x, y)) finishPlayer();
    }
    @Override public void keyReleased(KeyEvent e) {}
    @Override public void mousePressed(MouseEvent e) {}
    @Override public void mouseReleased(MouseEvent e) {}
    @Override public void mouseEntered(MouseEvent e) {}
    @Override public void mouseExited(MouseEvent e) {}
}
