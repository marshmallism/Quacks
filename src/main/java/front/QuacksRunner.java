package front;

import javax.swing.*;
import java.awt.*;

//notes for later, bugs noticed so far: when you stop you cant restart
public class QuacksRunner {
    private static QuacksFrame frame;
    private static JPanel currentPanel = null;
    private static boolean instructionsFromGame = false;
    public static GameScreenPanel gameScreen;
    public static final InstructionsPanel instructionsPanel = new InstructionsPanel();
    public static final ScoringTrackPanel scoringPanel = new ScoringTrackPanel();
    public static final StartScreenPanel startScreen = new StartScreenPanel();
    public static final PlayerPanel playerPanel = new PlayerPanel();

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            frame = new QuacksFrame();
            frame.setVisible(true);
            showStartScreen();
        });
    }

    // Shows one panel and hides the rest
    private static void show(JPanel panel) {
        if (currentPanel != null) {
            currentPanel.setVisible(false);
            frame.remove(currentPanel);
        }
        currentPanel = panel;
        if (gameScreen != null)
            gameScreen.setVisible(false);
        instructionsPanel.setVisible(false);
        scoringPanel.setVisible(false);
        startScreen.setVisible(false);

        panel.setBounds(0, 0, frame.getWidth(), frame.getHeight());
        frame.add(panel, BorderLayout.CENTER);
        panel.setVisible(true);
        frame.revalidate();
        frame.repaint();
    }

    public static void showStartScreen() {
        show(startScreen);
    }
    public static void showGame(int numPlayers, int set) {
        // in case the select screen sends 0 when a click misses the buttons
        numPlayers = Math.max(2, Math.min(4, numPlayers));
        set = Math.max(1, Math.min(4, set));
        gameScreen = new GameScreenPanel(numPlayers, set);
        show(gameScreen);
    }

    public static void showGameScreen() {
        if (gameScreen != null)
            show(gameScreen);
        else
            showStartScreen();
    }
    public static void showPlayers() { show(playerPanel);}
    public static void showInstructionsPanel() {
        showInstructionsPanel(false);
    }
    public static void showInstructionsPanel(boolean fromGame) {
        instructionsFromGame = fromGame;
        instructionsPanel.resetPage();
        show(instructionsPanel);
    }

    public static void returnFromInstructions() {
        if (instructionsFromGame)
            showGameScreen();
        else
            showStartScreen();
    }
    public static void showScoringTrackPanel() {
        show(scoringPanel);
    }
}