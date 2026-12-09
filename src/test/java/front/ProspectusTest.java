package front;

import back.Chip;
import back.ChipColor;
import back.FortuneCard;
import back.FortuneDeck;
import back.FortuneRule;
import back.FortuneType;
import back.Player;
import back.QuacksGame;

import javax.swing.*;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.util.List;
import java.util.EnumSet;
import java.util.Map;
import java.util.Random;

import org.junit.jupiter.api.Test;
import static back.ChipColor.*;
import static org.junit.jupiter.api.Assertions.*;

class ProspectusTest {
    @Test
    void setupStartsWithThreeSetBooksAndFourScoreboardSeals() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GameScreenPanel panel = game(4, 2);
            assertEquals(2, panel.g.getSet());
            for (Player player : panel.g.getPlayers()) {
                assertEquals(4, countInBag(player, WHITE, 1));
                assertEquals(2, countInBag(player, WHITE, 2));
                assertEquals(1, countInBag(player, WHITE, 3));
                assertEquals(1, countInBag(player, GREEN, 1));
                assertEquals(1, countInBag(player, ORANGE, 1));
                assertEquals(0, player.getDropletPos());
                assertEquals(1, player.getRubies());
                assertTrue(player.isFlaskFull());
            }
            BufferedImage screen = render(panel);
            for (int index : new int[]{0, 1, 3}) {
                assertNotEquals(backgroundPixel(panel, panel.bookBox[index]), pixel(screen, panel.bookBox[index]));
            }
            for (int index : new int[]{2, 4}) {
                assertEquals(backgroundPixel(panel, panel.bookBox[index]), pixel(screen, panel.bookBox[index]));
            }
            click(panel, panel.scoreboard);
            ScoringTrackPanel track = QuacksRunner.scoringPanel;
            BufferedImage initial = render(track);
            int red = trackPixel(initial, 108, 329);
            int gold = trackPixel(initial, 160, 329);
            int blue = trackPixel(initial, 108, 379);
            int green = trackPixel(initial, 160, 379);
            assertEquals(4, java.util.Set.of(red, gold, blue, green).size());
            assertTrue(new Color(trackPixel(initial, 173, 147)).getRed() > 180);
        });
    }

    @Test
    void explosionOffersEitherPointsOrCoins() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (boolean keepPoints : new boolean[]{true, false}) {
                GameScreenPanel panel = game(2, 1);
                panel.g.setPhase(QuacksGame.Phase.POTION);
                Player player = player(panel, 0);
                place(panel, 0, WHITE, 3);
                place(panel, 0, WHITE, 2);
                place(panel, 0, WHITE, 2);
                nextChip(player, WHITE, 1);
                key(panel, KeyEvent.VK_Q);
                assertTrue(player.isExploded());
                assertTrue(player.isFlaskFull());
                int bagSize = player.getBagSize();
                key(panel, KeyEvent.VK_Q);
                assertEquals(bagSize, player.getBagSize());
                key(panel, KeyEvent.VK_L);
                assertTrue(booleanField(panel, "waitingForExplosionChoice"));
                key(panel, keepPoints ? KeyEvent.VK_Q : KeyEvent.VK_A);
                assertEquals(keepPoints ? 1 : 0, player.getCurrentScore());
                assertEquals(keepPoints ? 0 : 9, coins(panel, 0));
                ShopPanel shop = openShop(panel);
                assertEquals(keepPoints, ((java.util.Set<?>) field(shop, "finishedPlayers")).contains(player));
            }
        });
    }

    @Test
    void protectedExplosionKeepsBothScoringRewardsButNoBonusDie() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GameScreenPanel panel = game(2, 2);
            Player player = player(panel, 0);
            place(panel, 0, WHITE, 3);
            place(panel, 0, WHITE, 3);
            place(panel, 0, BLUE, 1);
            nextChip(player, WHITE, 2);
            key(panel, KeyEvent.VK_Q);
            assertTrue(player.isExploded());
            key(panel, KeyEvent.VK_L);
            assertFalse(booleanField(panel, "waitingForExplosionChoice"));
            assertEquals(2, player.getCurrentScore());
            assertEquals(10, coins(panel, 0));
            assertEquals(-1, ((int[]) field(panel, "dieRolls"))[0]);
        });
    }

    @Test
    void immediateRedYellowAndBlueEffectsStillWork() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GameScreenPanel panel = game(2, 1);
            place(panel, 0, ORANGE, 1);
            place(panel, 0, RED, 1);
            assertEquals(3, player(panel, 0).getCurrentPosition());
            place(panel, 0, WHITE, 1);
            place(panel, 0, YELLOW, 1);
            assertEquals(0, player(panel, 0).getPot().getWhiteSum());
            assertEquals(5, player(panel, 0).getCurrentPosition());

            GameScreenPanel fourthSet = game(2, 4);
            Player player = player(fourthSet, 0);
            player.getPot().setRatOffset(4);
            place(fourthSet, 0, BLUE, 1);
            assertEquals(5, player.getCurrentPosition());
            assertEquals(1, player.getTotalScore());
        });
    }

    @Test
    void purpleTradePromptsDuringEvaluationAndUpgradesOneBrewedChip() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GameScreenPanel panel = game(2, 4);
            startRound(panel, 3);
            Player player = player(panel, 0);
            Chip traded = place(panel, 0, BLUE, 1);
            for (int i = 0; i < 3; i++) place(panel, 0, PURPLE, 1);
            int blueStock = panel.g.getSupply().getRemaining(BLUE, 4);
            boolean[] promptSeen = {false};
            SwingUtilities.invokeLater(() -> {
                promptSeen[0] = field(panel, "fortunePrompt") != null;
                key(panel, KeyEvent.VK_2);
            });
            stopBoth(panel);
            assertTrue(promptSeen[0]);
            assertTrue(booleanField(panel, "evaluationReadyForBuying"));
            assertEquals(4, player.getCurrentPosition());
            assertEquals(5, coins(panel, 0));
            assertFalse(player.getBag().getDrawnChips().contains(traded));
            assertEquals(1, countInBag(player, BLUE, 4));
            assertEquals(blueStock - 1, panel.g.getSupply().getRemaining(BLUE, 4));
            panel.g.startNewRound();
            assertFalse(player.getBag().getAvailableChips().contains(traded));
        });
    }

    @Test
    void purpleExchangeUsesPotChipsAndStartsWithTheRoundLeader() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GameScreenPanel panel = game(2, 4);
            startRound(panel, 4);
            Player first = player(panel, 0);
            Player second = player(panel, 1);
            for (int i = 0; i < 2; i++) {
                place(panel, i, BLUE, i + 1);
                for (int count = 0; count <= i; count++) place(panel, i, PURPLE, 1);
            }
            nextChip(first, RED, 1);
            var order = new java.util.ArrayList<Player>();
            panel.g.applyPurpleExchanges((player, message, choices) -> {
                order.add(player);
                assertEquals(2, choices.size());
                return 1;
            });
            assertEquals(List.of(second, first), order);
            assertEquals(1, countInBag(first, BLUE, 2));
            assertEquals(1, countInBag(second, BLUE, 4));
        });
    }

    @Test
    void flaskImageReturnsPendingWhiteChipAndKeepsThePotionSafe() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GameScreenPanel panel = game(2, 1);
            Player player = player(panel, 0);
            place(panel, 0, WHITE, 1);
            Chip white = nextChip(player, WHITE, 2);
            key(panel, KeyEvent.VK_Q);
            assertTrue(booleanField(panel, "waitingForFlask"));
            click(panel, panel.flaskBox[0]);
            assertFalse(player.isFlaskFull());
            assertTrue(player.getBag().getAvailableChips().contains(white));
            assertEquals(1, player.getPot().getWhiteSum());
        });
    }

    @Test
    void stoppingPaysPrintedSpaceAndZeroBlackChipsEarnNothing() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GameScreenPanel panel = game(2, 1);
            Player player = player(panel, 0);
            player.getPot().setRatOffset(4);
            place(panel, 0, ORANGE, 1);
            player(panel, 1).getPot().setRatOffset(8);
            click(panel, panel.stopBox[0]);
            int bagSize = player.getBagSize();
            key(panel, KeyEvent.VK_Q);
            assertEquals(bagSize, player.getBagSize());
            key(panel, KeyEvent.VK_L);
            assertEquals(1, player.getCurrentScore());
            assertEquals(6, coins(panel, 0));
            assertEquals(9, coins(panel, 1));
            assertEquals(0, player.getDropletPos());
        });
    }

    @Test
    void blackChipTieMovesDropletsButAddsNoCoins() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GameScreenPanel panel = game(2, 1);
            for (int i = 0; i < 2; i++) place(panel, i, BLACK, 1);
            seededDice(panel, 3, 4);
            stopBoth(panel);
            for (int i = 0; i < 2; i++) {
                assertEquals(2, coins(panel, i));
                assertEquals(1, player(panel, i).getDropletPos());
            }
        });
    }

    @Test
    void setOneLateGreenChipsAndPurpleStillPayTheirBonuses() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GameScreenPanel panel = game(2, 1);
            startRound(panel, 3);
            place(panel, 0, PURPLE, 1);
            place(panel, 0, GREEN, 1);
            place(panel, 0, GREEN, 1);
            player(panel, 1).getPot().setRatOffset(5);
            stopBoth(panel);
            assertEquals(3, player(panel, 0).getRubies());
            assertEquals(1, player(panel, 0).getCurrentScore());
        });
    }

    @Test
    void roundNineShowsOnlyTheActiveBrewerAndAdvancesOnStop() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GameScreenPanel panel = game(2, 4);
            startRound(panel, 9);
            nextChip(player(panel, 0), YELLOW, 1);
            nextChip(player(panel, 1), ORANGE, 1);
            BufferedImage firstTurn = render(panel);
            assertNotEquals(backgroundPixel(panel, panel.cauldronBox[0]), pixel(firstTurn, panel.cauldronBox[0]));
            assertEquals(backgroundPixel(panel, panel.cauldronBox[1]), pixel(firstTurn, panel.cauldronBox[1]));
            click(panel, panel.bagBox[1]);
            key(panel, KeyEvent.VK_P);
            key(panel, KeyEvent.VK_L);
            assertEquals(0, player(panel, 1).getCurrentPosition());
            assertFalse(player(panel, 1).isStopped());
            click(panel, panel.bagBox[0]);
            assertEquals(2, player(panel, 0).getCurrentPosition());
            assertEquals(0, player(panel, 1).getCurrentPosition());
            key(panel, KeyEvent.VK_A);
            BufferedImage secondTurn = render(panel);
            assertEquals(backgroundPixel(panel, panel.cauldronBox[0]), pixel(secondTurn, panel.cauldronBox[0]));
            assertNotEquals(backgroundPixel(panel, panel.cauldronBox[1]), pixel(secondTurn, panel.cauldronBox[1]));
            key(panel, KeyEvent.VK_P);
            assertEquals(1, player(panel, 1).getCurrentPosition());
            click(panel, panel.stopBox[1]);
            assertEquals(QuacksGame.Phase.EVALUATION, panel.g.getPhase());
            assertEquals(3, coins(panel, 0));
            assertEquals(2, coins(panel, 1));
        });
    }

    @Test
    void roundNineFlaskKeepsTheTurnAndAnExplosionPassesItClockwise() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GameScreenPanel panel = game(4, 4);
            startRound(panel, 9);
            Player first = player(panel, 0);
            nextChip(first, WHITE, 1);
            click(panel, panel.bagBox[0]);
            assertTrue(booleanField(panel, "waitingForFlask"));
            key(panel, KeyEvent.VK_L);
            assertTrue(booleanField(panel, "waitingForFlask"));
            key(panel, KeyEvent.VK_A);
            assertEquals(0, panel.g.getFinalRoundBrewerIndex());
            assertEquals(1, first.getCurrentPosition());
            place(panel, 0, WHITE, 3);
            place(panel, 0, WHITE, 3);
            nextChip(first, WHITE, 1);
            click(panel, panel.bagBox[0]);
            assertTrue(first.isExploded());
            assertEquals(1, panel.g.getFinalRoundBrewerIndex());
            key(panel, KeyEvent.VK_L);
            assertEquals(3, panel.g.getFinalRoundBrewerIndex());
            key(panel, KeyEvent.VK_M);
            assertEquals(2, panel.g.getFinalRoundBrewerIndex());
            key(panel, KeyEvent.VK_X);
            assertTrue(booleanField(panel, "waitingForExplosionChoice"));
        });
    }

    @Test
    void hoveringShowsCurrentBagWithoutDrawingOrRevealingItsOrder() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            // toss some duplicates in so we can check the counts too
            GameScreenPanel panel = game(2, 1);
            Player player = player(panel, 0);
            List<Chip> bag = player.getBag().getAvailableChips();
            bag.clear();
            nextChip(player, BLUE, 2);
            nextChip(player, WHITE, 2);
            nextChip(player, BLUE, 2);
            nextChip(player, WHITE, 1);
            List<Chip> order = List.copyOf(bag);
            BufferedImage closed = render(panel);
            panel.mouseMoved(new MouseEvent(panel, MouseEvent.MOUSE_MOVED, 0, 0,
                    (int) panel.bagBox[0].getCenterX() / 2, (int) panel.bagBox[0].getCenterY() / 2,
                    0, false, MouseEvent.NOBUTTON));
            assertEquals(new Color(249, 230, 191).getRGB(), render(panel).getRGB(356, 84));
            assertEquals(order, bag);
            player.getBag().draw();
            assertEquals(Map.of(2, 1), player.getBag().getIngredientCounts().get(WHITE));
            assertEquals(Map.of(2, 2), player.getBag().getIngredientCounts().get(BLUE));
            panel.mouseExited(new MouseEvent(panel, MouseEvent.MOUSE_EXITED, 0, 0, 0, 0, 0, false));
            assertEquals(closed.getRGB(356, 84), render(panel).getRGB(356, 84));
        });
    }

    @Test
    void bonusDieHasTwoOnePointFacesIncludingOnTheFortuneCard() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GameScreenPanel panel = game(2, 1);
            Player player = player(panel, 0);
            Random random = (Random) field(panel.g, "random");
            for (int face = 0; face < 6; face++) {
                Random probe = new Random();
                long seed = 0;
                while (true) {
                    probe.setSeed(seed);
                    if (probe.nextInt(6) == face) break;
                    seed++;
                }
                random.setSeed(seed);
                int points = player.getCurrentScore();
                int droplet = player.getDropletPos();
                int rubies = player.getRubies();
                int pumpkins = (int) countInBag(player, ORANGE, 1);
                assertEquals(Math.min(face, 4), panel.g.rollBonusDie(player));
                assertEquals(face == 0 ? 2 : face >= 4 ? 1 : 0, player.getCurrentScore() - points);
                assertEquals(face == 1 ? 1 : 0, player.getDropletPos() - droplet);
                assertEquals(face == 2 ? 1 : 0, countInBag(player, ORANGE, 1) - pumpkins);
                assertEquals(face == 3 ? 1 : 0, player.getRubies() - rubies);
            }
            panel.g.setPhase(QuacksGame.Phase.FORTUNE);
            reveal(panel, FortuneType.PURPLE, FortuneRule.ROLL_THE_DIE);
            seededDice(panel, 5, 4);
            int points = player.getCurrentScore();
            key(panel, KeyEvent.VK_ENTER);
            assertEquals(points + 1, player.getCurrentScore());
            assertEquals(1, player(panel, 1).getCurrentScore());
            assertDoesNotThrow(() -> render(panel));
        });
    }

    @Test
    void fortuneDeckContainsEveryRuleAndItsArtwork() {
        FortuneDeck deck = new FortuneDeck();
        EnumSet<FortuneRule> rules = EnumSet.noneOf(FortuneRule.class);
        while (!deck.isEmpty()) {
            FortuneCard card = deck.nextCard();
            assertTrue(rules.add(card.getRule()));
            assertNotNull(card.getImage());
            assertFalse(card.getDescription().isBlank());
        }
        assertEquals(EnumSet.allOf(FortuneRule.class), rules);
    }

    @Test
    void fortuneCardsApplyAtTheRightTimeAndClearNextRound() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GameScreenPanel panel = game(2, 1);
            panel.g.setPhase(QuacksGame.Phase.FORTUNE);
            reveal(panel, FortuneType.PURPLE, FortuneRule.BEGINNERS_BONUS);
            assertEquals(1, countInBag(player(panel, 0), GREEN, 1));
            key(panel, KeyEvent.VK_ENTER);
            assertEquals(2, countInBag(player(panel, 0), GREEN, 1));
            assertEquals(2, countInBag(player(panel, 1), GREEN, 1));
            panel.g.startNewRound();
            assertNull(panel.g.getCurrentFortune());
            reveal(panel, FortuneType.BLUE, FortuneRule.PUMPKIN_PATCH_PARTY);
            key(panel, KeyEvent.VK_ENTER);
            nextChip(player(panel, 0), ORANGE, 1);
            key(panel, KeyEvent.VK_Q);
            assertEquals(2, player(panel, 0).getCurrentPosition());
        });
    }

    @Test
    void trailingPlayerStillGetsRatTailsAndBrewsFromTheRatStone() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GameScreenPanel panel = game(2, 1);
            startRound(panel, 3);
            panel.g.setPhase(QuacksGame.Phase.FORTUNE);
            player(panel, 1).addTotalScore(8);
            reveal(panel, FortuneType.BLUE, FortuneRule.MAGIC_POTION);
            key(panel, KeyEvent.VK_ENTER);
            assertEquals(3, player(panel, 0).getRatStonePos());
            assertEquals(0, player(panel, 1).getRatStonePos());
            nextChip(player(panel, 0), ORANGE, 1);
            key(panel, KeyEvent.VK_Q);
            assertEquals(4, player(panel, 0).getCurrentPosition());
        });
    }

    @Test
    void nextRoundMovesTheLiveFlameAndRevealsYellow() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GameScreenPanel panel = game(2, 1);
            click(panel, panel.scoreboard);
            ScoringTrackPanel track = QuacksRunner.scoringPanel;
            BufferedImage firstRound = render(track);
            stopBoth(panel);
            finishShopping(openShop(panel), 2);
            finishRubies(panel);
            assertEquals(2, panel.g.getRound());
            assertTrue(panel.g.isIngredientUnlocked(YELLOW));
            assertFalse(panel.g.isIngredientUnlocked(PURPLE));
            BufferedImage secondRound = render(track);
            assertNotEquals(trackPixel(firstRound, 173, 147), trackPixel(secondRound, 173, 147));
            assertNotEquals(trackPixel(firstRound, 212, 218), trackPixel(secondRound, 212, 218));
            BufferedImage secondRoundBoard = render(panel);
            assertNotEquals(backgroundPixel(panel, panel.bookBox[4]), pixel(secondRoundBoard, panel.bookBox[4]));
        });
    }

    @Test
    void tiedBonusDiePlayersBothGetTheirReward() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GameScreenPanel panel = game(2, 1);
            seededDice(panel, 3, 0);
            stopBoth(panel);
            assertEquals(2, player(panel, 0).getRubies());
            assertEquals(2, player(panel, 1).getCurrentScore());
            assertTrue(booleanField(panel, "bonusDieTie"));
        });
    }

    @Test
    void anExplodedPlayerStillGetsTheScoringSpaceRuby() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GameScreenPanel panel = game(2, 4);
            player(panel, 0).getPot().setRatOffset(0);
            place(panel, 0, WHITE, 3);
            place(panel, 0, WHITE, 3);
            place(panel, 0, WHITE, 2);
            player(panel, 1).getPot().setRatOffset(4);
            seededDice(panel, 1, 1);
            key(panel, KeyEvent.VK_L);
            assertEquals(2, player(panel, 0).getRubies());
            assertEquals(2, player(panel, 1).getRubies());
        });
    }

    @Test
    void scoreboardShowsPendingAndBankedPointsWithTiedMarkers() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GameScreenPanel panel = game(2, 1);
            for (int i = 0; i < 2; i++) player(panel, i).getPot().setRatOffset(5);
            // same rolls here so the scores stay tied
            seededDice(panel, 1, 1);
            click(panel, panel.scoreboard);
            ScoringTrackPanel track = QuacksRunner.scoringPanel;
            BufferedImage zero = render(track);
            stopBoth(panel);
            assertEquals(1, player(panel, 0).getCurrentScore());
            assertEquals(1, player(panel, 1).getCurrentScore());
            BufferedImage scored = render(track);
            assertNotEquals(trackPixel(zero, 44, 421), trackPixel(scored, 44, 421));
            assertNotEquals(trackPixel(zero, 60, 421), trackPixel(scored, 60, 421));
            player(panel, 0).addTotalScore(50);
            BufferedImage wrapped = render(track);
            assertNotEquals(trackPixel(scored, 121, 319), trackPixel(wrapped, 121, 319));
            assertEquals(trackPixel(scored, 44, 421), trackPixel(wrapped, 44, 421));
            panel.g.startNewRound();
            assertEquals(51, player(panel, 0).getTotalScore());
            assertEquals(0, player(panel, 0).getCurrentScore());
            assertEquals(trackPixel(wrapped, 44, 421), trackPixel(render(track), 44, 421));
        });
    }

    @Test
    void shoppingBuysTwoDifferentAffordableColors() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GameScreenPanel panel = game(2, 1);
            Player player = player(panel, 0);
            player.getPot().setRatOffset(8);
            stopBoth(panel);
            assertEquals(new Color(249, 230, 191).getRGB(), render(panel).getRGB(380, 231));
            // try a pumpkin twice, only the first one should go through
            ShopPanel shop = openShop(panel);
            selectShopPlayer(shop, 0);
            shopKey(shop, 'o');
            assertEquals(6, coins(panel, 0));
            shopKey(shop, 'o');
            assertEquals(6, coins(panel, 0));
            shopKey(shop, 'g');
            shopKey(shop, '4');
            assertEquals(6, coins(panel, 0));
            shopKey(shop, '1');
            assertEquals(2, coins(panel, 0));
            assertEquals(2, countInBag(player, ORANGE, 1));
            assertEquals(2, countInBag(player, GREEN, 1));
        });
    }

    @Test
    void spendingRubiesMovesDropletResetsRatStoneAndRotatesStartPlayer() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GameScreenPanel panel = game(2, 1);
            startRound(panel, 3);
            Player player = player(panel, 0);
            player.addRubies(2);
            player.setRatStonePos(3);
            player(panel, 1).addRubies(2);
            assertEquals(0, panel.g.playerInTurnOrder(0));
            stopBoth(panel);
            int droplet = player.getDropletPos();
            int rubies = player.getRubies();
            finishShopping(openShop(panel), 2);
            click(panel, rectangles(panel, "dropletSpendBox")[0]);
            click(panel, rectangles(panel, "skipRubyBox")[1]);
            assertEquals(droplet + 1, player.getDropletPos());
            assertEquals(rubies - 2, player.getRubies());
            assertEquals(0, player.getRatStonePos());
            assertEquals(4, panel.g.getRound());
            assertEquals(1, panel.g.playerInTurnOrder(0));
        });
    }

    @Test
    void finalWinnerUsesPointsThenPotAndAllowsAnExactTie() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GameScreenPanel panel = game(2, 1);
            startRound(panel, 9);
            Player first = player(panel, 0);
            Player second = player(panel, 1);
            first.addTotalScore(20);
            second.addTotalScore(20);
            first.getPot().setRatOffset(1);
            second.getPot().setRatOffset(2);
            seededDice(panel, 1, 4);
            stopBoth(panel);
            finishShopping(openShop(panel), 2);
            finishRubies(panel);
            assertEquals(QuacksGame.Phase.END, panel.g.getPhase());
            assertEquals(List.of(second), panel.g.getWinners());
            assertDoesNotThrow(() -> render(panel));
            first.addCurrentScore(1);
            assertEquals(List.of(first), panel.g.getWinners());
            second.addTotalScore(1);
            first.getPot().setRatOffset(2);
            assertEquals(List.of(first, second), panel.g.getWinners());
        });
    }

    private static GameScreenPanel game(int players, int set) {
        QuacksRunner.showGame(players, set);
        GameScreenPanel panel = QuacksRunner.gameScreen;
        panel.g.setPhase(QuacksGame.Phase.POTION);
        ((Random) field(panel.g, "random")).setSeed(1);
        render(panel);
        return panel;
    }

    private static void startRound(GameScreenPanel panel, int round) {
        while (panel.g.getRound() < round) panel.g.startNewRound();
        panel.g.setPhase(QuacksGame.Phase.POTION);
    }

    private static Player player(GameScreenPanel panel, int index) {
        return panel.g.getPlayers().get(index);
    }

    private static Chip nextChip(Player player, ChipColor color, int value) {
        Chip chip = new Chip(color, value);
        player.getBag().getAvailableChips().addFirst(chip);
        return chip;
    }

    private static Chip place(GameScreenPanel panel, int index, ChipColor color, int value) {
        Player player = player(panel, index);
        nextChip(player, color, value);
        Chip chip = player.getBag().draw();
        panel.g.handleDraw(index, chip, (ignored, message, options) -> 0);
        return chip;
    }

    private static long countInBag(Player player, ChipColor color, int value) {
        return player.getBag().getAvailableChips().stream()
                .filter(chip -> chip.getColor() == color && chip.getValue() == value).count();
    }

    private static void reveal(GameScreenPanel panel, FortuneType type, FortuneRule rule) {
        @SuppressWarnings("unchecked")
        List<FortuneCard> deck = (List<FortuneCard>) field(field(panel.g, "deck"), "cards");
        deck.clear();
        deck.add(new FortuneCard(type, rule, null));
        click(panel, panel.fortune);
        assertTrue(deck.isEmpty());
        assertEquals(rule, panel.g.getCurrentFortune().getRule());
    }

    private static void seededDice(GameScreenPanel panel, int first, int second) {
        Random probe = new Random();
        for (long seed = 0; seed < 10000; seed++) {
            probe.setSeed(seed);
            if (probe.nextInt(6) == first && probe.nextInt(6) == second) {
                ((Random) field(panel.g, "random")).setSeed(seed);
                return;
            }
        }
        fail("Could not find a seed for those two rolls");
    }

    private static void stopBoth(GameScreenPanel panel) {
        key(panel, KeyEvent.VK_A);
        key(panel, KeyEvent.VK_L);
    }

    private static ShopPanel openShop(GameScreenPanel panel) {
        click(panel, (Rectangle) field(panel, "goToShopButton"));
        ShopPanel shop = QuacksRunner.shopPanel;
        render(shop);
        return shop;
    }

    private static void selectShopPlayer(ShopPanel shop, int index) {
        shop.mouseClicked(mouse(shop, rectangles(shop, "playerAreas")[index], MouseEvent.MOUSE_CLICKED));
    }

    private static void finishShopping(ShopPanel shop, int players) {
        for (int i = 0; i < players; i++) {
            selectShopPlayer(shop, i);
            shop.keyPressed(new KeyEvent(shop, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_ENTER, '\n'));
        }
    }

    private static void finishRubies(GameScreenPanel panel) {
        Rectangle[] skip = rectangles(panel, "skipRubyBox");
        for (int i = 0; i < skip.length && booleanField(panel, "waitingForRefill"); i++) click(panel, skip[i]);
        if (booleanField(panel, "waitingForRefill")) click(panel, (Rectangle) field(panel, "rubyContinueButton"));
    }

    private static void key(GameScreenPanel panel, int code) {
        panel.keyPressed(new KeyEvent(panel, KeyEvent.KEY_PRESSED, 0, 0, code, KeyEvent.CHAR_UNDEFINED));
    }

    private static void shopKey(ShopPanel panel, char letter) {
        panel.keyTyped(new KeyEvent(panel, KeyEvent.KEY_TYPED, 0, 0, KeyEvent.VK_UNDEFINED, letter));
    }

    private static void click(GameScreenPanel panel, Rectangle rectangle) {
        panel.mousePressed(mouse(panel, rectangle, MouseEvent.MOUSE_PRESSED));
    }

    private static MouseEvent mouse(JPanel panel, Rectangle rectangle, int id) {
        return new MouseEvent(panel, id, 0, 0, (int) rectangle.getCenterX() / 2,
                (int) rectangle.getCenterY() / 2, 1, false, MouseEvent.BUTTON1);
    }

    private static BufferedImage render(JPanel panel) {
        panel.setSize(960, 540);
        panel.doLayout();
        BufferedImage image = new BufferedImage(960, 540, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        panel.paint(graphics);
        graphics.dispose();
        return image;
    }

    private static int trackPixel(BufferedImage image, int x, int y) {
        double scale = (540 - 52 - 3) / 498.0;
        return image.getRGB((int) Math.round((960 - 631 * scale) / 2 + x * scale),
                (int) Math.round(52 + y * scale));
    }

    private static int backgroundPixel(GameScreenPanel panel, Rectangle rectangle) {
        BufferedImage background = new BufferedImage(960, 540, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = background.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(panel.bg, 0, 0, 960, 540, null);
        g.dispose();
        return pixel(background, rectangle);
    }

    private static int pixel(BufferedImage image, Rectangle area) {
        return image.getRGB((int) area.getCenterX() / 2, (int) area.getCenterY() / 2);
    }

    private static int coins(GameScreenPanel panel, int player) {
        return ((int[]) field(panel, "playerCoins"))[player];
    }

    private static Rectangle[] rectangles(Object target, String name) {
        return (Rectangle[]) field(target, name);
    }

    private static boolean booleanField(Object target, String name) {
        return (boolean) field(target, name);
    }

    private static Object field(Object target, String name) {
        try {
            Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(target);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
