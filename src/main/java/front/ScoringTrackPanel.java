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

    // 4 starting sockets on the brown wooden board, for players with 0 VP
    private static final int[][] WOODEN_BOARD_STARTS = {
            {370, 745}, // Top-left socket
            {515, 745}, // Top-right socket
            {380, 850}, // Bottom-left socket
            {525, 850}  // Bottom-right socket
    };

    // oscillating center coordinates for spaces
    private static final int[][] TRACK_COORDS = {
            {442, 805},  // 0 (fallback; 0 VP uses WOODEN_BOARD_STARTS[playerIndex])
            {132, 955},  // 1 (bottom-left corner)
            {155, 875},  // 2 (oscillates right)
            {122, 795},  // 3 (oscillates left)
            {155, 712},  // 4 (oscillates right)
            {122, 630},  // 5 (oscillates left)
            {155, 545},  // 6 (oscillates right)
            {122, 462},  // 7 (oscillates left)
            {155, 380},  // 8 (oscillates right)
            {185, 298},  // 9 (steps inward)
            {135, 218},  // 10 (oscillates left)
            {192, 165},  // 11 (steps inward below 12/13)
            {135, 98},   // 12 (top-left corner, up)
            {245, 118},  // 13 (oscillates down)
            {355, 98},   // 14 (oscillates up)
            {470, 118},  // 15 (oscillates down)
            {585, 98},   // 16 (oscillates up)
            {695, 118},  // 17 (oscillates down)
            {810, 98},   // 18 (oscillates up)
            {925, 118},  // 19 (oscillates down)
            {1045, 98},  // 20 (oscillates up)
            {1165, 118}, // 21 (oscillates down)
            {1280, 98},  // 22 (oscillates up)
            {1395, 118}, // 23 (oscillates down)
            {1510, 98},  // 24 (oscillates up)
            {1625, 118}, // 25 (oscillates down)
            {1785, 98},  // 26 (top-right corner, up)
            {1725, 190}, // 27 (oscillates left)
            {1785, 275}, // 28 (oscillates right)
            {1725, 360}, // 29 (oscillates left)
            {1785, 445}, // 30 (oscillates right)
            {1725, 530}, // 31 (oscillates left)
            {1785, 615}, // 32 (oscillates right)
            {1725, 700}, // 33 (oscillates left)
            {1785, 785}, // 34 (oscillates right)
            {1725, 870}, // 35 (oscillates left)
            {1785, 950}, // 36 (oscillates right)
            {1720, 965}, // 37 (bottom-right corner, down)
            {1605, 945}, // 38 (oscillates up)
            {1495, 965}, // 39 (oscillates down)
            {1385, 945}, // 40 (oscillates up)
            {1275, 965}, // 41 (oscillates down)
            {1165, 945}, // 42 (oscillates up)
            {1055, 965}, // 43 (oscillates down)
            {945, 945},  // 44 (oscillates up)
            {835, 965},  // 45 (oscillates down)
            {720, 945},  // 46 (oscillates up)
            {605, 965},  // 47 (oscillates down)
            {490, 945},  // 48 (oscillates up)
            {380, 965},  // 49 (oscillates down)
            {265, 945}   // 50 (next to 1 on bottom row)
    };

    // flame turn marker positions for rounds
    private static final int[][] ROUND_COORDS = {
            {520, 315}, {650, 445}, {775, 315}, {900, 445}, {1025, 315},
            {1150, 445}, {1275, 315}, {1400, 445}, {1540, 380}
    };

    private BufferedImage[] markers;
    private BufferedImage track;
    private BufferedImage flame;
    private BufferedImage seal50;
    private BufferedImage scrollImg;
    private QuacksGame game;
    private final int numPlayers;
    private final Rectangle backButton = new Rectangle(800, 1005, 320, 68);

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
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);

        if (track != null) {
            g.drawImage(track, 0, 0, getWidth(), getHeight(), null);
        }
        g.scale(getWidth() / (double) ART_WIDTH, getHeight() / (double) ART_HEIGHT);

        this.game = QuacksRunner.gameScreen != null ? QuacksRunner.gameScreen.g : this.game;

        int round = game != null ? Math.max(1, Math.min(9, game.getRound())) : 1;
        if (flame != null) {
            int[] rc = ROUND_COORDS[round - 1];
            g.drawImage(flame, rc[0] - 28, rc[1] - 35, 56, 70, null);
        }

        if (game != null) {
            ArrayList<Player> players = game.getPlayers();
            int[] spaces = new int[players.size()];
            int[] totals = new int[players.size()];

            for (int i = 0; i < players.size(); i++) {
                Player pl = players.get(i);
                int totalVP = Math.max(0, pl.getTotalScore() + pl.getCurrentScore());
                totals[i] = totalVP;
                if (totalVP == 0) {
                    spaces[i] = 0;
                } else {
                    int space = totalVP % 50;
                    spaces[i] = (space == 0) ? 50 : space;
                }
            }

            int markerDiameter = 56;
            int radius = markerDiameter / 2;

            for (int i = 0; i < players.size(); i++) {
                int space = spaces[i];
                int totalVP = totals[i];

                int centerX;
                int centerY;

                if (totalVP == 0) {
                    int[] startSocket = WOODEN_BOARD_STARTS[i % WOODEN_BOARD_STARTS.length];
                    centerX = startSocket[0];
                    centerY = startSocket[1];
                } else {
                    int[] pt = TRACK_COORDS[space];
                    // nudge horizontally to avoid overlapping markers for players on the same space
                    int sameBefore = 0;
                    int sameTotal = 0;
                    for (int j = 0; j < players.size(); j++) {
                        if (totals[j] > 0 && spaces[j] == space) {
                            if (j < i) sameBefore++;
                            sameTotal++;
                        }
                    }
                    int stackOffsetX = (sameTotal > 1) ? (int) ((sameBefore - (sameTotal - 1) / 2.0) * 14) : 0;
                    centerX = pt[0] + stackOffsetX;
                    centerY = pt[1];
                }

                if (totalVP >= 50 && seal50 != null) {
                    g.drawImage(seal50, centerX - 34, centerY - 34, 68, 68, null);
                }

                if (markers[i] != null) {
                    g.drawImage(markers[i], centerX - radius, centerY - radius, markerDiameter, markerDiameter, null);
                }

                // if looped around 50, add 50 inside circle
                if (totalVP > 50) {
                    String badge = "50";
                    g.setFont(new Font("Georgia", Font.BOLD, 24));
                    FontMetrics fm = g.getFontMetrics();
                    int textX = centerX - fm.stringWidth(badge) / 2;
                    int textY = centerY + (fm.getAscent() - fm.getDescent()) / 2;

                    g.setColor(new Color(20, 10, 5, 230));
                    g.drawString(badge, textX - 1, textY - 1);
                    g.drawString(badge, textX + 1, textY - 1);
                    g.drawString(badge, textX - 1, textY + 1);
                    g.drawString(badge, textX + 1, textY + 1);

                    g.setColor(Color.WHITE);
                    g.drawString(badge, textX, textY);
                }
            }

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
                int vp = totals[i];
                g.drawString(pl.getName() + ": " + vp + " VP  |  " + pl.getRubies() + " Rubies  |  "
                        + pl.getRatTails() + " Rat Tails", 730, 645 + i * 36);
            }
        }

        if (scrollImg != null) {
            g.drawImage(scrollImg, backButton.x, backButton.y, backButton.width, backButton.height, null);
        }
        g.setColor(new Color(55, 28, 12));
        g.setFont(new Font("Georgia", Font.BOLD, 22));
        g.drawString("RETURN TO GAME", backButton.x + 56, backButton.y + 42);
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