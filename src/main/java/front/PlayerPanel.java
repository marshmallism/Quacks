package front;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.*;
import java.io.InputStream;
import java.util.Objects;

public class PlayerPanel extends JPanel implements MouseListener {
    private static final int ART_WIDTH = 1920;
    private static final int ART_HEIGHT = 1080;

    int numPlayers;
    int set;
    BufferedImage[] images;
    int scrollLength, scrollHeight;
    Font fancy;
    String state = "players";

    // the scrolls are drawn in a row, so the click boxes are worked out the same way (count = how many scrolls on the screen)
    private Rectangle scrollBox(int i, int count) {
        int length = ART_WIDTH / 7;
        int height = ART_HEIGHT / 8;
        int xPadding = ART_WIDTH / 6;
        int middlePadding = (ART_WIDTH - 2 * xPadding - length * count) / (count - 1);
        return new Rectangle(length * i + middlePadding * i + xPadding, ART_HEIGHT / 7 * 4, length, height);
    }

    public PlayerPanel() {
        images = new BufferedImage[3];
        try {
            images[0] = ImageIO.read(Objects.requireNonNull(PlayerPanel.class.getResource("/Background/HowManyPlayerScreen.png")));
            images[1] = ImageIO.read(Objects.requireNonNull(PlayerPanel.class.getResource("/Background/SetScreen.png")));
            images[2] = ImageIO.read(Objects.requireNonNull(PlayerPanel.class.getResource("/Background/Scroll.png")));
            try (InputStream fontStream = Objects.requireNonNull(
                    PlayerPanel.class.getResourceAsStream("/Fonts/EFCO Brookshire.ttf"))) {
                Font baseFont = Font.createFont(Font.TRUETYPE_FONT, fontStream);
                fancy = baseFont.deriveFont(Font.PLAIN, 48);
            }
        } catch (Exception e) {
            e.printStackTrace();
            fancy = getFont().deriveFont(Font.PLAIN, 48);
        }
        addMouseListener(this);
    }
    public void paint(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        scrollLength = w/7;
        scrollHeight = h/8;
        int xPadding, middle, middlePadding;

        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setFont(fancy);
        FontMetrics metrics = g2d.getFontMetrics(fancy);
        if (state.equals("players")) {
            g2d.drawImage(images[1], 0, 0, w, h, null);
            xPadding = w/6;
            middle = w - 2 * xPadding;
            middlePadding = (middle - scrollLength * 3) / 2;
            for (int i = 0; i < 3; i++) {
                g2d.drawImage(images[2], scrollLength * i + middlePadding * i + xPadding, h / 7 * 4, scrollLength, scrollHeight, null);
                String text = i + 2 + "";
                int x = (scrollLength - metrics.stringWidth(text)) / 2;
                int y = ((scrollHeight - metrics.getHeight()) / 2) + metrics.getAscent();
                g2d.drawString(text, x + scrollLength * i + middlePadding * i + xPadding, y + h / 7 * 4);
            }
        } else if (state.equals("set")) {
            g2d.drawImage(images[0], 0, 0, w, h, null);
            xPadding = w/6;
            middle = w - 2 * xPadding;
            middlePadding = (middle - scrollLength * 4) / 3;
            for (int i = 0; i < 4; i++) {
                g2d.drawImage(images[2], scrollLength * i + middlePadding * i + xPadding, h / 7 * 4, scrollLength, scrollHeight, null);
                String text = i + 1 + "";
                int x = (scrollLength - metrics.stringWidth(text)) / 2;
                int y = ((scrollHeight - metrics.getHeight()) / 2) + metrics.getAscent();
                g2d.drawString(text, x + scrollLength * i + middlePadding * i + xPadding, y + h / 7 * 4);
            }
        }
    }
    @Override
    public void mouseClicked(MouseEvent e) {
        if (e.getButton() != MouseEvent.BUTTON1) {
            return; // left button only
        }
        int x = e.getX() * ART_WIDTH / getWidth();
        int y = e.getY() * ART_HEIGHT / getHeight();
        if (state.equals("players")) {
            for (int i = 0; i < 3; i++) {
                if (scrollBox(i, 3).contains(x, y)) {
                    numPlayers = i + 2;
                    state = "set";
                }
            }
            repaint();
        } else if (state.equals("set")) {
            for (int i = 0; i < 4; i++) {
                if (scrollBox(i, 4).contains(x, y)) {
                    set = i + 1;
                    state = "players";
                    QuacksRunner.showGame(numPlayers, set);
                }
            }
            repaint();
        }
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
