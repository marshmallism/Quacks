package front;

import back.*;
import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Objects;

public class ScoringTrackPanel extends JPanel implements MouseListener {
    private static final int ART_WIDTH = 1920;
    private static final int ART_HEIGHT = 1080;

    // 0..50 track centers around the border of Scoreboard.png (in 1920x1080 coords)
    private static final int[][] TRACK_COORDS = new int[51][2];
    static {
        // Space 0/50 at bottom-left, 1..14 up left edge, 15..26 across top, 27..37 down right edge, 38..49 across bottom
        TRACK_COORDS[0] = new int[]{245, 955};
        for (int i = 1; i <= 14; i++) {
            TRACK_COORDS[i] = new int[]{118, 955 - (i - 1) * 63};
        }
        for (int i = 15; i <= 26; i++) {
            TRACK_COORDS[i] = new int[]{245 + (i - 15) * 124, 118};
        }
        for (int i = 27; i <= 37; i++) {
            TRACK_COORDS[i] = new int[]{1795, 180 + (i - 27) * 72};
        }
        for (int i = 38; i <= 49; i++) {
            TRACK_COORDS[i] = new int[]{1670 - (i - 38) * 118, 955};
        }
        TRACK_COORDS[50] = new int[]{245, 955};
    }

    // Lantern positions for Rounds 1..9
    private static final int[][] ROUND_COORDS = {
            {445, 360}, {575, 455}, {710, 360}, {845, 455}, {980, 360},
            {1115, 455}, {1250, 360}, {1385, 455}, {1525, 405}
    };

    private BufferedImage[] markers;
    private BufferedImage track;
    private BufferedImage flame;
    private BufferedImage seal50;
    private BufferedImage scrollImg;
    private QuacksGame game;
    private final int numPlayers;
    private final Rectangle backButton = new Rectangle(800, 980, 320, 82);

    public ScoringTrackPanel(int p) {
        this.numPlayers = p;
        this.game = QuacksRunner.gameScreen != null ? QuacksRunner.gameScreen.g : null;
        String[] s = {"red", "gold", "blue", "green"};
        markers = new BufferedImage[p];
        try {
            for (int i = 0; i < p; i++) {
                markers[i] = ImageIO.read(Objects.requireNonNull(
                        ScoringTrackPanel.class.getResource("/The Circles/scoring_marker_" + s[i] + ".png")));
            }
            track = ImageIO.read(Objects.requireNonNull(
                    ScoringTrackPanel.class.getResource("/The Boards/Scoreboard.png")));
            flame = ImageIO.read(Objects.requireNonNull(
                    ScoringTrackPanel.class.getResource("/The Circles/flame_turn_marker.png")));
            seal50 = ImageIO.read(Objects.requireNonNull(
                    ScoringTrackPanel.class.getResource("/The Circles/seal_0_50.png")));
            scrollImg = ImageIO.read(Objects.requireNonNull(
                    ScoringTrackPanel.class.getResource("/Background/Scroll.png")));
        } catch (Exception e) {
            e.printStackTrace();
        }
        addMouseListener(this);
    }

    @Override
    protected void paintComponent(Graphics gr) {
        super.paintComponent(gr);
        Graphics2D g = (Graphics2D) gr.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.drawImage(track, 0, 0, getWidth(), getHeight(), null);
        g.scale(getWidth() / (double) ART_WIDTH, getHeight() / (double) ART_HEIGHT);

        int round = game != null ? Math.max(1, Math.min(9, game.getRound())) : 1;
        if (flame != null) {
            int[] rc = ROUND_COORDS[round - 1];
            g.drawImage(flame, rc[0] - 28, rc[1] - 35, 56, 70, null);
        }

        if (game != null) {
            ArrayList<Player> players = game.getPlayers();
            for (int i = 0; i < players.size(); i++) {
                Player pl = players.get(i);
                int totalVP = pl.getTotalScore() + pl.getCurrentScore();
                int space = totalVP % 50;
                if (totalVP >= 50 && space == 0) space = 50;
                int[] pt = TRACK_COORDS[space];
                int offsetX = (i % 2 == 0 ? -16 : 16);
                int offsetY = (i < 2 ? -16 : 16);

                if (totalVP >= 50 && seal50 != null) {
                    g.drawImage(seal50, pt[0] + offsetX - 30, pt[1] + offsetY - 30, 60, 60, null);
                }
                if (markers[i] != null) {
                    g.drawImage(markers[i], pt[0] + offsetX - 24, pt[1] + offsetY - 24, 48, 48, null);
                }
            }

            // Standings banner in center
            g.setColor(new Color(45, 25, 10, 215));
            g.fillRoundRect(680, 565, 560, 240, 20, 20);
            g.setColor(new Color(230, 190, 110));
            g.setStroke(new BasicStroke(3f));
            g.drawRoundRect(680, 565, 560, 240, 20, 20);
            g.setFont(new Font("Georgia", Font.BOLD, 24));
            g.drawString("ROUND " + round + " / 9  —  STANDINGS", 785, 605);
            g.setFont(new Font("Georgia", Font.BOLD, 20));
            for (int i = 0; i < players.size(); i++) {
                Player pl = players.get(i);
                int vp = pl.getTotalScore() + pl.getCurrentScore();
                g.drawString(pl.getName() + ": " + vp + " VP  |  " + pl.getRubies() + " Rubies  |  "
                        + pl.getRatTails() + " Rat Tails", 730, 645 + i * 36);
            }
        }

        if (scrollImg != null) {
            g.drawImage(scrollImg, backButton.x, backButton.y, backButton.width, backButton.height, null);
        }
        g.setColor(new Color(55, 28, 12));
        g.setFont(new Font("Georgia", Font.BOLD, 22));
        g.drawString("RETURN TO GAME", backButton.x + 56, backButton.y + 49);
        g.dispose();
    }

    @Override
    public void mousePressed(MouseEvent e) {
        if (e.getButton() != MouseEvent.BUTTON1) return;
        int x = e.getX() * ART_WIDTH / Math.max(1, getWidth());
        int y = e.getY() * ART_HEIGHT / Math.max(1, getHeight());
        if (backButton.contains(x, y)) {
            QuacksRunner.showGameScreen();
        }
    }

    @Override public void mouseClicked(MouseEvent e) {}
    @Override public void mouseReleased(MouseEvent e) {}
    @Override public void mouseEntered(MouseEvent e) {}
    @Override public void mouseExited(MouseEvent e) {}
}
