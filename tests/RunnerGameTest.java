package fruly.game;

import java.util.Random;

public final class RunnerGameTest {
    private static int checks;

    public static void main(String[] args) {
        testLanes();
        testJumpAndLanding();
        testCoinCollection();
        testObstacleCollision();
        testJumpClearsObstacle();
        testSpawnLeavesFreeLanes();
        testNoDuplicateCoins();
        testIntroSequence();
        testWaterFollowsPlayer();
        testFreezeDriedCrumbs();
        testObjectRecycling();
        System.out.println("RunnerGameTest: " + checks + " checks passed");
    }

    private static void testLanes() {
        RunnerGame game = new RunnerGame(new Random(1));
        check(RunnerGame.LANE_COUNT == 5, "five lanes");
        check(game.getTargetLane() == 2, "central starting lane");
        game.start();
        for (int index = 0; index < 10; index++) {
            game.changeLane(-1);
        }
        check(game.getTargetLane() == 0, "left boundary");
        for (int index = 0; index < 10; index++) {
            game.changeLane(1);
        }
        check(game.getTargetLane() == 4, "right boundary");
        check(RunnerGame.laneX(0) == -2.7f, "outer left lane position");
        check(RunnerGame.laneX(4) == 2.7f, "outer right lane position");
    }

    private static void testJumpAndLanding() {
        RunnerGame game = new RunnerGame(new Random(2));
        game.start();
        game.getObstacles().clear();
        game.jump();
        game.update(0.1f);
        check(game.getPlayerY() > 0f, "jump leaves the table");
        for (int index = 0; index < 100; index++) {
            game.update(0.02f);
        }
        check(game.getPlayerY() == 0f, "jump lands on the table");
    }

    private static void testCoinCollection() {
        RunnerGame game = new RunnerGame(new Random(3));
        game.start();
        game.getObstacles().clear();
        game.getCoinItems().clear();
        game.getCoinItems().add(new RunnerGame.Coin(game.getPlayerX(), 0.75f, 0.1f, 0f));
        game.update(0.01f);
        check(game.getCoinCount() == 1, "coin increments score");
        check(game.getCoinItems().isEmpty(), "collected coin is removed");
        check(!game.getParticles().isEmpty(), "collection creates particles");
    }

    private static void testObstacleCollision() {
        RunnerGame game = new RunnerGame(new Random(4));
        game.start();
        game.getObstacles().clear();
        game.getObstacles().add(new RunnerGame.Obstacle(game.getPlayerX(), 0.1f, 0.95f, 0.75f, 0.85f));
        game.update(0.01f);
        check(game.getState() == RunnerGame.State.GAME_OVER, "grounded obstacle collision");
    }

    private static void testJumpClearsObstacle() {
        RunnerGame game = new RunnerGame(new Random(5));
        game.start();
        game.getObstacles().clear();
        game.jump();
        for (int index = 0; index < 5; index++) {
            game.update(0.05f);
        }
        game.getObstacles().add(new RunnerGame.Obstacle(game.getPlayerX(), 0f, 0.95f, 0.75f, 0.85f));
        game.update(0.01f);
        check(game.getState() == RunnerGame.State.RUNNING, "jump clears obstacle");
    }

    private static void testSpawnLeavesFreeLanes() {
        RunnerGame game = new RunnerGame(new Random(6));
        for (int index = 0; index < 50; index++) {
            int before = game.getObstacles().size();
            game.spawnRow(-50f - index * 8f);
            int added = game.getObstacles().size() - before;
            check(added >= 1 && added <= 2, "spawn keeps at least three free lanes");
        }
    }

    private static void testNoDuplicateCoins() {
        RunnerGame game = new RunnerGame(new Random(8));
        for (int row = 0; row < 50; row++) {
            game.getCoinItems().clear();
            game.spawnRow(-50f - row * 8f);
            for (int first = 0; first < game.getCoinItems().size(); first++) {
                RunnerGame.Coin firstCoin = game.getCoinItems().get(first);
                for (int second = first + 1; second < game.getCoinItems().size(); second++) {
                    RunnerGame.Coin secondCoin = game.getCoinItems().get(second);
                    boolean samePosition = firstCoin.x == secondCoin.x
                            && firstCoin.y == secondCoin.y
                            && firstCoin.z == secondCoin.z;
                    check(!samePosition, "duplicate coin position");
                }
            }
        }
    }

    private static void testIntroSequence() {
        RunnerGame game = new RunnerGame(new Random(9));
        game.startIntro();
        check(game.getState() == RunnerGame.State.INTRO, "intro state starts");
        check(game.getGlassAngle() == 0f, "glass starts upright");
        for (int index = 0; index < 20; index++) {
            game.updateIntro(0.05f);
        }
        check(game.getGlassAngle() > 0f, "glass tips during intro");
        for (int index = 0; index < 80; index++) {
            game.updateIntro(0.05f);
        }
        check(game.getState() == RunnerGame.State.RUNNING, "intro hands over to running");
        check(game.getGlassAngle() == 105f, "glass tip angle is capped");
        check(game.getWaterZ() <= 2.3f, "water follows behind the strawberry");
        check(game.getIntroTime() >= 4.6f, "intro has a readable duration");
    }

    private static void testWaterFollowsPlayer() {
        RunnerGame game = new RunnerGame(new Random(11));
        game.start();
        game.getObstacles().clear();
        game.getCoinItems().clear();
        game.changeLane(1);
        for (int index = 0; index < 20; index++) {
            game.update(0.05f);
        }
        check(game.getPlayerX() > 0f, "player changes lane");
        check(game.getWaterX() > 0f, "water follows toward the player lane");
        check(game.getWaterX() < game.getPlayerX(), "water lags behind the player movement");
        check(Math.abs(game.getWaterZ() - 2.2f) <= 0.13f, "running waves stay behind the player");
    }

    private static void testFreezeDriedCrumbs() {
        RunnerGame game = new RunnerGame(new Random(10));
        game.start();
        game.getObstacles().clear();
        for (int index = 0; index < 3; index++) {
            game.update(0.05f);
        }
        check(!game.getParticles().isEmpty(), "running creates dry crumbs");
        check(game.getParticles().get(0).color != 0xFFD95A, "crumbs use strawberry colors");
    }

    private static void testObjectRecycling() {
        RunnerGame game = new RunnerGame(new Random(7));
        game.start();
        game.getObstacles().clear();
        game.getObstacles().add(new RunnerGame.Obstacle(0f, 7.99f, 0.95f, 0.75f, 0.85f));
        game.update(0.05f);
        check(game.getObstacles().isEmpty(), "objects recycle behind camera");
        check(game.getDistance() > 0f, "infinite distance advances");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
