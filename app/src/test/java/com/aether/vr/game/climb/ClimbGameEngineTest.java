package com.aether.vr.game.climb;

import org.junit.Test;
import static org.junit.Assert.*;

public class ClimbGameEngineTest {
    @Test
    public void cannotGrabUntilNextHoldIsInGaze() {
        ClimbGameEngine game = new ClimbGameEngine();
        assertFalse(game.grab());
        assertEquals(0, game.progress());
        game.focusAt(0.50f, 0.78f);
        assertTrue(game.grab());
        assertEquals(1, game.progress());
        assertEquals(90, game.stamina());
    }

    @Test
    public void wrongHoldDoesNotAdvanceRoute() {
        ClimbGameEngine game = new ClimbGameEngine();
        game.focusAt(0.72f, 0.68f);
        assertFalse(game.grab());
        assertEquals(0, game.progress());
    }

    @Test
    public void routeCompletesAfterAllNineGazeGrabs() {
        ClimbGameEngine game = new ClimbGameEngine();
        for (ClimbGameEngine.Hold hold : game.holds()) {
            game.focusAt(hold.x, hold.y);
            assertTrue("hold " + hold.id + " should be acquired", game.grab());
        }
        assertEquals(ClimbGameEngine.State.COMPLETE, game.state());
        assertEquals(game.totalHolds(), game.progress());
    }

    @Test
    public void checkpointAdvancesEveryFourHolds() {
        ClimbGameEngine game = new ClimbGameEngine();
        for (int i = 0; i < 4; i++) {
            ClimbGameEngine.Hold hold = game.holds().get(i);
            game.focusAt(hold.x, hold.y);
            assertTrue(game.grab());
        }
        assertEquals(4, game.checkpoint());
        assertEquals(85, game.stamina());
    }
}
