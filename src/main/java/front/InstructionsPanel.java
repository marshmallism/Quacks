package front;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.image.*;
import java.util.ArrayList;
import java.util.Objects;
import javax.imageio.ImageIO;
import javax.swing.*;

public class InstructionsPanel extends JPanel implements MouseListener {
    private static final int ART_WIDTH = 1920;
    private static final int ART_HEIGHT = 1080;

    private static final int CARD_WIDTH = 832;
    private static final int CARD_HEIGHT = 620;
    private static final int[] CARD_X = {557, 501, 546};
    private static final int[] CARD_Y = {187, 277, 232};

    private static final int DRAW_X = (ART_WIDTH - CARD_WIDTH) / 2;
    private static final int DRAW_Y = (ART_HEIGHT - CARD_HEIGHT) / 2;

    private static final Rectangle BACK_BOX   = new Rectangle(40, 548, 142, 44);
    private static final Rectangle RETURN_BOX = new Rectangle(253, 548, 317, 44);
    private static final Rectangle NEXT_BOX   = new Rectangle(642, 548, 140, 44);

    private BufferedImage background;
    private final ArrayList<BufferedImage> pages = new ArrayList<>();
    private int pageNum;

    public InstructionsPanel() {
        pageNum = 0;
        try {
            background = ImageIO.read(Objects.requireNonNull(
                    InstructionsPanel.class.getResource("/Background/StartScreen.png")));
            for (int i = 0; i < 3; i++) {
                BufferedImage full = ImageIO.read(Objects.requireNonNull(
                        InstructionsPanel.class.getResource("/Background/Instructions" + (i + 1) + ".png")));
                pages.add(full.getSubimage(CARD_X[i], CARD_Y[i], CARD_WIDTH, CARD_HEIGHT));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        addMouseListener(this);
    }

    public void resetPage() {
        pageNum = 0;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        int w = getWidth();
        int h = getHeight();
        if (background != null) g.drawImage(background, 0, 0, w, h, null);

        if (!pages.isEmpty()) {
            int x = DRAW_X * w / ART_WIDTH;
            int y = DRAW_Y * h / ART_HEIGHT;
            int cardW = CARD_WIDTH * w / ART_WIDTH;
            int cardH = CARD_HEIGHT * h / ART_HEIGHT;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.translate(x, y);
            g2.scale(cardW / (double) CARD_WIDTH, cardH / (double) CARD_HEIGHT);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.drawImage(pages.get(pageNum), 0, 0, CARD_WIDTH, CARD_HEIGHT, null);

            // Cover the old rule text with the same parchment color as the card,
            // then write controls and rules that match this game's actual inputs.
            g2.setColor(new Color(246, 218, 159));
            g2.fillRoundRect(18, 88, 590, 342, 8, 8);
            drawInstructionContent(g2, pageNum);
            g2.dispose();
        }
    }


    private void drawInstructionContent(Graphics2D g, int page) {
        g.setColor(new Color(65, 37, 19));
        g.setFont(new Font("Georgia", Font.BOLD, 17));

        if (page == 0) {
            drawSection(g, "1. Prepare your bag", "Each player starts with four white 1 chips, two white 2 chips, one white 3 chip, one orange 1 chip, and one green 1 chip.", 28, 108, 555);
            drawSection(g, "2. Set up your player area", "Place your droplet at the start of the cauldron, keep your flask full, and take your starting ruby. Rat stones help trailing players catch up in later rounds.", 28, 208, 555);
            drawSection(g, "3. Start each round", "Before revealing the Fortune Teller card, click your bag to inspect its ingredients. Click the Fortune card or scroll to reveal the card and apply its rule. Yellow books appear from Round 2; purple books from Round 3.", 28, 322, 555);
        } else if (page == 1) {
            drawSection(g, "1. Mouse controls", "Click DRAW on your player bag to draw a chip. Click STOP when you want to stop brewing. Click the bag before the Fortune card is revealed to view its ingredients.", 28, 108, 555);
            drawSection(g, "2. Keyboard controls", "Player 1: Q = DRAW / YES, A = STOP / NO\nPlayer 2: P = DRAW / YES, L = STOP / NO\nPlayer 3: Z = DRAW / YES, X = STOP / NO\nPlayer 4: N = DRAW / YES, M = STOP / NO", 28, 218, 555);
            drawSection(g, "3. Watch the white chips", "Add the values of the white chips in your pot. If the total goes over 7, your pot explodes and you must stop drawing. After drawing a white chip, use YES / your DRAW key to use a full flask if the option appears and your pot has not exploded.", 28, 360, 555);
        } else {
            drawSection(g, "1. Other mouse clicks", "Click the Fortune card or scroll to reveal the round card. Click the instruction plank for these pages and the scoreboard plank to open the score track. Click the on-screen choices whenever a prompt appears.", 28, 108, 555);
            drawSection(g, "2. Score and shop", "After everyone stops or explodes, score the space after your last chip. Players who did not explode can roll the bonus die. Collect rubies and victory points; an exploded player chooses victory points OR coins. Buy up to two different ingredient colors in the shop.", 28, 218, 555);
            drawSection(g, "3. Continue and win", "Return chips to your bag, keep permanent rewards, and move to the next round. The game lasts 9 rounds. In the final round, convert every 5 coins or 2 rubies into 1 victory point. The highest victory-point total wins; ties use the furthest scoring marker, then the fullest pot.", 28, 340, 555);
        }
    }

    private void drawSection(Graphics2D g, String title, String body, int x, int y, int width) {
        g.setColor(new Color(91, 48, 20));
        g.setFont(new Font("Georgia", Font.BOLD, 17));
        g.drawString(title, x, y);
        g.setColor(new Color(65, 37, 19));
        g.setFont(new Font("Georgia", Font.PLAIN, 13));
        int lineY = y + 19;
        for (String paragraphLine : body.split("\\n")) {
            for (String line : wrapText(g, paragraphLine, width)) {
                g.drawString(line, x, lineY);
                lineY += 16;
            }
        }
    }

    private java.util.List<String> wrapText(Graphics2D g, String text, int width) {
        java.util.ArrayList<String> lines = new java.util.ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split("\\s+")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (g.getFontMetrics().stringWidth(candidate) > width && line.length() > 0) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (line.length() > 0) lines.add(line.toString());
        return lines;
    }

    private boolean hit(Rectangle box, int x, int y) {
        return x >= DRAW_X + box.x && x <= DRAW_X + box.x + box.width
                && y >= DRAW_Y + box.y && y <= DRAW_Y + box.y + box.height;
    }

    @Override
    public void mousePressed(MouseEvent e) {
        if (e.getButton() != MouseEvent.BUTTON1) return;
        int x = e.getX() * ART_WIDTH / Math.max(1, getWidth());
        int y = e.getY() * ART_HEIGHT / Math.max(1, getHeight());

        if (hit(RETURN_BOX, x, y)) {
            QuacksRunner.returnFromInstructions();
        } else if (hit(NEXT_BOX, x, y) && pageNum < pages.size() - 1) {
            pageNum++;
            repaint();
        } else if (hit(BACK_BOX, x, y) && pageNum > 0) {
            pageNum--;
            repaint();
        }
    }

    @Override public void mouseClicked(MouseEvent e) {}
    @Override public void mouseReleased(MouseEvent e) {}
    @Override public void mouseEntered(MouseEvent e) {}
    @Override public void mouseExited(MouseEvent e) {}
}
