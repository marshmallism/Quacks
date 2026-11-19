
package front;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Objects;

public class GameScreenPanel extends JPanel {


    private static final int ART_WIDTH = 1920;
    private static final int ART_HEIGHT = 1080;

    private BufferedImage background;
    private BufferedImage cauldron;
    private BufferedImage bag;

    private BufferedImage[] flasks;
    private BufferedImage[] droplets;
    private BufferedImage[] ratStones;


    private final int[][] playerPositions = {
            {55, 105},
            {1345, 105},
            {55, 575},
            {1345, 575}
    };


    private final String[] playerColors = {
            "red", "gold", "blue", "green"
    };

    private double scaleFactor;
    private int offsetX;
    private int offsetY;

    public GameScreenPanel(int numPlayers, int set) {

        setBackground(Color.BLACK);

        flasks = new BufferedImage[4];
        droplets = new BufferedImage[4];
        ratStones = new BufferedImage[4];

        loadImages();
    }


    private void loadImages() {

        try {
            background = ImageIO.read(Objects.requireNonNull(
                    getClass().getResource("/Background/GameScreen.png")));

            cauldron = ImageIO.read(Objects.requireNonNull(
                    getClass().getResource("/The Boards/Cauldron.png")));

            bag = ImageIO.read(Objects.requireNonNull(
                    getClass().getResource("/FlaskBagRubyExplosion/Bag.png")));

            // Flasks
            flasks[0] = ImageIO.read(Objects.requireNonNull(
                    getClass().getResource("/FlaskBagRubyExplosion/RedFlask.png")));

            flasks[1] = ImageIO.read(Objects.requireNonNull(
                    getClass().getResource("/FlaskBagRubyExplosion/YellowFlask.png")));

            flasks[2] = ImageIO.read(Objects.requireNonNull(
                    getClass().getResource("/FlaskBagRubyExplosion/BlueFlask.png")));

            flasks[3] = ImageIO.read(Objects.requireNonNull(
                    getClass().getResource("/FlaskBagRubyExplosion/GreenFlask.png")));

            // Droplet markers
            droplets[0] = ImageIO.read(Objects.requireNonNull(
                    getClass().getResource("/The Circles/droplet_red.png")));

            droplets[1] = ImageIO.read(Objects.requireNonNull(
                    getClass().getResource("/The Circles/droplet_gold.png")));

            droplets[2] = ImageIO.read(Objects.requireNonNull(
                    getClass().getResource("/The Circles/droplet_blue.png")));

            droplets[3] = ImageIO.read(Objects.requireNonNull(
                    getClass().getResource("/The Circles/droplet_green.png")));

            // Rat-tail markers
            ratStones[0] = ImageIO.read(Objects.requireNonNull(
                    getClass().getResource("/The Circles/rat_stone_red.png")));

            ratStones[1] = ImageIO.read(Objects.requireNonNull(
                    getClass().getResource("/The Circles/rat_stone_gold.png")));

            ratStones[2] = ImageIO.read(Objects.requireNonNull(
                    getClass().getResource("/The Circles/rat_stone_blue.png")));

            ratStones[3] = ImageIO.read(Objects.requireNonNull(
                    getClass().getResource("/The Circles/rat_stone_green.png")));

        } catch (Exception e) {
            e.printStackTrace();
        }
    }


    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        if (background == null || cauldron == null) {
            return;
        }

        Graphics2D g2 = (Graphics2D) g.create();


        scaleFactor = Math.min(
                getWidth() / (double) ART_WIDTH,
                getHeight() / (double) ART_HEIGHT
        );

        offsetX = (int) ((getWidth() - ART_WIDTH * scaleFactor) / 2);
        offsetY = (int) ((getHeight() - ART_HEIGHT * scaleFactor) / 2);

        g2.translate(offsetX, offsetY);
        g2.scale(scaleFactor, scaleFactor);

        g2.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
        );

        g2.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR
        );


        g2.drawImage(background, 0, 0, ART_WIDTH, ART_HEIGHT, null);


        drawPlayers(g2);

        g2.dispose();
    }


    private void drawPlayers(Graphics2D g2) {

        for (int i = 0; i < 4; i++) {

            int x = playerPositions[i][0];
            int y = playerPositions[i][1];

            drawPlayerArea(g2, x, y, i);
        }
    }


    private void drawPlayerArea(Graphics2D g2, int x, int y, int player) {

        // Cauldron
        g2.drawImage(cauldron, x, y, 520, 315, null);


        if (bag != null) {
            g2.drawImage(bag, x + 465, y + 205, 75, 80, null);
        }


        if (flasks[player] != null) {
            g2.drawImage(
                    flasks[player],
                    x + 390,
                    y + 205,
                    65,
                    78,
                    null
            );
        }


        if (droplets[player] != null) {
            g2.drawImage(
                    droplets[player],
                    x + 245,
                    y + 170,
                    27,
                    27,
                    null
            );
        }


        if (ratStones[player] != null) {
            g2.drawImage(
                    ratStones[player],
                    x + 390,
                    y + 48,
                    27,
                    27,
                    null
            );
        }
    }
}
