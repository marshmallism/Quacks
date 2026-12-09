package front;

import back.*;
import javax.swing.*;
import java.awt.*;
import java.io.IOException;

public class QuacksRunner {

    private static QuacksFrame frame;
    private static JPanel currentPanel = null;
    private static boolean instructionsFromGame = false;

    public static GameScreenPanel gameScreen;
    public static ShopPanel shopPanel;
    public static ScoringTrackPanel scoringPanel;

    public static final InstructionsPanel instructionsPanel = new InstructionsPanel();
    public static final StartScreenPanel startScreen = new StartScreenPanel();
    public static final PlayerPanel playerPanel = new PlayerPanel();

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            frame = new QuacksFrame();
            frame.setVisible(true);
            showStartScreen();
        });
    }

    private static void show(JPanel panel) {
        if (frame == null || panel == null) return;

        // Replace the displayed panel completely. This avoids leaving an old
        // panel layered underneath the new one when switching Game <-> Shop.
        frame.getContentPane().removeAll();
        currentPanel = panel;

        panel.setBounds(0, 0, frame.getContentPane().getWidth(),
                frame.getContentPane().getHeight());
        frame.getContentPane().add(panel, BorderLayout.CENTER);

        panel.setVisible(true);
        frame.getContentPane().revalidate();
        frame.getContentPane().repaint();

        // Focus must be requested after Swing has attached the panel.
        SwingUtilities.invokeLater(panel::requestFocusInWindow);
    }

    public static void showStartScreen() { show(startScreen); }

    public static void showGame(int numPlayers, int set) {
        // just in case the setup screen sends us a weird number
        numPlayers = Math.max(2, Math.min(4, numPlayers));
        set = Math.max(1, Math.min(4, set));
        try {
            gameScreen = new GameScreenPanel(numPlayers, set);
        } catch (IOException e) {
            System.getLogger(QuacksRunner.class.getName()).log(System.Logger.Level.ERROR, e.getMessage(), e);
            JOptionPane.showMessageDialog(frame, e.getMessage(), "Unable to start game", JOptionPane.ERROR_MESSAGE);
            return;
        }
        show(gameScreen);
    }

    public static void showGameScreen() {
        // back to the same game so nobody loses their pot
        if (gameScreen != null) show(gameScreen);
        else showStartScreen();
    }

    public static void showShop(QuacksGame game,
                                ShopPanel.CoinReader coinReader,
                                ShopPanel.PurchaseHandler purchaseHandler,
                                Runnable afterShop) {
        if (game == null) return;

        shopPanel = new ShopPanel(game, coinReader, purchaseHandler, () -> {
            // Always return to the same GameScreenPanel instance. The callback
            // completes the post-shopping rules before the panel is displayed.
            try {
                if (afterShop != null) afterShop.run();
            } finally {
                showGameScreen();
            }
        });
        show(shopPanel);
    }

    public static void showPlayers() { show(playerPanel); }

    public static void showInstructionsPanel() { showInstructionsPanel(false); }

    public static void showInstructionsPanel(boolean fromGame) {
        // gotta remember where they opened this from
        instructionsFromGame = fromGame;
        instructionsPanel.resetPage();
        show(instructionsPanel);
    }

    public static void returnFromInstructions() {
        if (instructionsFromGame) showGameScreen();
        else showStartScreen();
    }

    public static void showScoringTrackPanel(QuacksGame game) {
        // give it the game we already got so the scores come with it
        scoringPanel = new ScoringTrackPanel(game);
        show(scoringPanel);
    }
}
