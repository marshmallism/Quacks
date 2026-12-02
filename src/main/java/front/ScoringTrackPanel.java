package front;
import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Objects;

public class ScoringTrackPanel extends JPanel implements MouseListener {
    BufferedImage[] markers;
    BufferedImage track;
    BufferedImage flame;
    int[] positions;
    int turn;

    public ScoringTrackPanel(int p) {
        String[] s = {"blue", "gold", "green", "red"};
        positions = new int[p];
        markers = new BufferedImage[p];
        try {
            for (int i = 0; i < p; i++) {
                markers[i] = ImageIO.read(Objects.requireNonNull(ScoringTrackPanel.class.getResource("/The Circles/scoring_marker_"+s[i]+".png")));
            }
            track = ImageIO.read(Objects.requireNonNull(ScoringTrackPanel.class.getResource("/The Boards/Scoreboard.png")));
            flame = ImageIO.read(Objects.requireNonNull(ScoringTrackPanel.class.getResource("/The Circles/flame_turn_marker.png")));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    public void paint(Graphics g) {
        g.drawImage(track, 0, 0, getWidth(), getHeight(), null);
    }
    public void nextTurn() {
        turn++;
    }
    public void updatePositions(int[] arr) {
        for (int i = 0; i < positions.length; i++) {
            positions[i] += arr[i];
        }
    }
    @Override
    public void mouseClicked(MouseEvent e) {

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
