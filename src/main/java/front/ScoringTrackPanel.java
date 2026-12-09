package front;

import back.Player;
import back.QuacksGame;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Objects;

public class ScoringTrackPanel extends JPanel implements MouseListener {
    private static final int ART_WIDTH = 1920;
    private static final int ART_HEIGHT = 1080;
    private static final Rectangle BACK_BOX = new Rectangle(24, 10, 320, 88);
    private static final int BOARD_WIDTH = 631;
    private static final int BOARD_HEIGHT = 467;
    private static final int[] SEAL_X = {121, 173, 121, 173};
    private static final int[] SEAL_Y = {319, 319, 369, 369};
    private static final int[][] ROUND_SPACES = {
            {173, 147}, {212, 218}, {253, 148}, {292, 215}, {333, 148},
            {373, 215}, {414, 148}, {454, 215}, {499, 148}
    };
    // Centers of the 50 numbered spaces in Scoreboard.png.
    private static final int[][] SCORE_SPACES = {
            {52, 421}, {52, 377}, {74, 344}, {53, 310}, {71, 278},
            {52, 243}, {76, 211}, {51, 177}, {76, 148}, {52, 114},
            {71, 79}, {52, 42}, {89, 42}, {128, 42}, {165, 42},
            {201, 42}, {239, 42}, {274, 42}, {312, 42}, {350, 42},
            {387, 42}, {426, 42}, {463, 42}, {502, 42}, {541, 42},
            {579, 42}, {566, 77}, {584, 110}, {563, 144}, {587, 177},
            {564, 211}, {587, 245}, {566, 278}, {584, 312}, {565, 346},
            {587, 378}, {585, 421}, {547, 421}, {507, 421}, {469, 421},
            {431, 421}, {391, 421}, {354, 421}, {314, 421}, {277, 421},
            {239, 421}, {202, 421}, {165, 421}, {128, 421}, {91, 421}
    };

    private final QuacksGame game;
    private final BufferedImage background = readImage("/Background/GameScreen.png");
    private final BufferedImage menuArt = QuacksRunner.startScreen.getMenuArt();
    private final BufferedImage track = readImage("/The Boards/Scoreboard.png");
    private final BufferedImage flame = readImage("/The Circles/flame_turn_marker.png");
    private final BufferedImage seal = readImage("/The Circles/seal_0_50.png");
    private final BufferedImage[] markers = new BufferedImage[4];

    public ScoringTrackPanel(QuacksGame game) {
        this.game = game;
        setBackground(new Color(42, 26, 16));
        String[] colors = {"red", "gold", "blue", "green"};
        for (int i = 0; i < game.getPlayers().size(); i++) {
            markers[i] = readImage("/The Circles/scoring_marker_" + colors[i] + ".png");
        }
        addMouseListener(this);
        registerKeyboardAction(event -> QuacksRunner.showGameScreen(),
                KeyStroke.getKeyStroke("ESCAPE"), WHEN_IN_FOCUSED_WINDOW);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        int headerHeight = Math.max(35, 104 * getHeight() / ART_HEIGHT);
        double scale = Math.min((getWidth() - 20) / (double) BOARD_WIDTH,
                (getHeight() - headerHeight - 3) / (double) (BOARD_HEIGHT + 31));
        if (scale <= 0) return;

        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.drawImage(background, 0, 0, getWidth(), getHeight(), null);
        drawBackControl(g);
        g.translate((getWidth() - BOARD_WIDTH * scale) / 2, headerHeight);
        g.scale(scale, scale);
        g.drawImage(track, 0, 0, BOARD_WIDTH, BOARD_HEIGHT, null);

        // The artwork has a flame printed at round one. Cover it with an empty holder.
        g.drawImage(track, 162, 110, 190, 151, 322, 110, 350, 151, null);
        g.setColor(new Color(66, 39, 18));
        g.fillOval(165, 110, 16, 17);
        g.setColor(new Color(255, 213, 77));
        g.setFont(new Font("Georgia", Font.BOLD, 13));
        g.drawString("1", 169, 123);

        int[] round = ROUND_SPACES[game.getRound() - 1];
        g.drawImage(flame, round[0] - 11, round[1] - 15, 22, 26, null);

        // grab both scores since the round might still be going
        int[] scores = new int[game.getPlayers().size()];
        for (int i = 0; i < scores.length; i++) {
            Player player = game.getPlayers().get(i);
            scores[i] = player.getTotalScore() + player.getCurrentScore();
            drawSeal(g, i, scores[i]);
        }

        for (int i = 0; i < scores.length; i++) {
            if (scores[i] <= 0) continue;
            // once the score goes past fifty it comes around again
            int space = (scores[i] - 1) % SCORE_SPACES.length;
            int offset = 0;
            int tied = 0;
            for (int j = 0; j < scores.length; j++) {
                if (scores[j] > 0 && (scores[j] - 1) % SCORE_SPACES.length == space) {
                    if (j < i) offset++;
                    tied++;
                }
            }
            int x = SCORE_SPACES[space][0];
            int y = SCORE_SPACES[space][1];
            // scoot these over a bit when they land on the same spot
            if (tied > 1) {
                x += offset % 2 == 0 ? -8 : 8;
                if (tied > 2) y += offset < 2 ? -8 : 8;
            }
            drawMarker(g, i, x, y);
        }

        g.setColor(new Color(55, 34, 20));
        g.fillRoundRect(0, BOARD_HEIGHT + 3, BOARD_WIDTH, 25, 10, 10);
        g.setFont(new Font("Georgia", Font.BOLD, 14));
        int legendWidth = BOARD_WIDTH / scores.length;
        for (int i = 0; i < scores.length; i++) {
            int x = i * legendWidth + 14;
            drawMarker(g, i, x, BOARD_HEIGHT + 15);
            g.setColor(new Color(249, 230, 191));
            g.drawString(game.getPlayers().get(i).getName() + "  " + scores[i] + " VP", x + 13, BOARD_HEIGHT + 20);
        }
        g.dispose();
    }

    private void drawBackControl(Graphics2D graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.scale(getWidth() / (double) ART_WIDTH, getHeight() / (double) ART_HEIGHT);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(new Font("Georgia", Font.BOLD, 22));
        g.setColor(new Color(42, 26, 16));
        g.drawString("Esc to return", BACK_BOX.x + BACK_BOX.width + 20, BACK_BOX.y + 52);
        g.translate(BACK_BOX.x, BACK_BOX.y);
        g.scale(BACK_BOX.width / 390.0, BACK_BOX.height / 110.0);
        // The menu art has its labels baked in. Reuse the wood and an unlabeled strip of the plaque.
        g.drawImage(menuArt, 0, 0, 390, 110, 765, 698, 1155, 808, null);
        g.drawImage(menuArt, 156, 32, 240, 75, 1007, 730, 1091, 773, null);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(new Font("Georgia", Font.BOLD, 32));
        g.setColor(new Color(42, 26, 16));
        String label = "Back to Game";
        g.drawString(label, (390 - g.getFontMetrics().stringWidth(label)) / 2, 65);
        g.dispose();
    }

    @Override
    public void mouseClicked(MouseEvent event) {
        if (event.getButton() != MouseEvent.BUTTON1 || getWidth() == 0 || getHeight() == 0) return;
        int x = event.getX() * ART_WIDTH / getWidth();
        int y = event.getY() * ART_HEIGHT / getHeight();
        if (BACK_BOX.contains(x, y)) QuacksRunner.showGameScreen();
    }

    @Override public void mousePressed(MouseEvent event) {}
    @Override public void mouseReleased(MouseEvent event) {}
    @Override public void mouseEntered(MouseEvent event) {}
    @Override public void mouseExited(MouseEvent event) {}

    private void drawSeal(Graphics2D g, int player, int score) {
        int x = SEAL_X[player];
        int y = SEAL_Y[player];
        g.drawImage(seal, x - 18, y - 17, 36, 34, null);
        drawMarker(g, player, x - 13, y + 10);
        if (score >= 50) {
            g.setColor(new Color(44, 28, 16));
            g.fillOval(x - 11, y - 11, 23, 22);
            g.setFont(new Font("Georgia", Font.BOLD, 11));
            g.setColor(new Color(255, 233, 183));
            String points = Integer.toString(score / 50 * 50);
            g.drawString(points, x - g.getFontMetrics().stringWidth(points) / 2, y + 4);
        }
    }

    private void drawMarker(Graphics2D g, int player, int x, int y) {
        g.setColor(new Color(255, 237, 196));
        // little rim so the dot is easier to see
        g.fillOval(x - 8, y - 8, 16, 16);
        g.drawImage(markers[player], x - 7, y - 7, 14, 14, null);
    }

    private BufferedImage readImage(String path) {
        try {
            return ImageIO.read(Objects.requireNonNull(ScoringTrackPanel.class.getResource(path), path));
        } catch (IOException e) {
            throw new IllegalStateException("Could not load scoreboard artwork " + path, e);
        }
    }
}
