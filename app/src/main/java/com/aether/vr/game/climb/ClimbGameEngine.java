package com.aether.vr.game.climb;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Deterministic gameplay state for the Stage 1 gaze-to-grab climbing slice.
 * Input is look-at-target + explicit grab; no hand tracking is implied.
 */
public final class ClimbGameEngine {
    public enum State { READY, CLIMBING, FALLEN, COMPLETE }

    public static final class Hold {
        public final int id;
        public final float x;
        public final float y;

        Hold(int id, float x, float y) {
            this.id = id;
            this.x = x;
            this.y = y;
        }
    }

    private static final float[] HOLD_X = {0.50f, 0.72f, 0.34f, 0.60f, 0.26f, 0.48f, 0.76f, 0.42f, 0.63f};
    private static final float[] HOLD_Y = {0.78f, 0.68f, 0.58f, 0.48f, 0.38f, 0.29f, 0.20f, 0.12f, 0.06f};
    private static final float FOCUS_RADIUS = 0.105f;

    private final List<Hold> holds;
    private State state = State.READY;
    private int progress;
    private int checkpoint;
    private int stamina = 100;
    private Hold focused;
    private String message = "Look at the highlighted hold, then grab.";

    public ClimbGameEngine() {
        List<Hold> items = new ArrayList<>();
        for (int i = 0; i < HOLD_X.length; i++) {
            items.add(new Hold(i, HOLD_X[i], HOLD_Y[i]));
        }
        holds = Collections.unmodifiableList(items);
    }

    public List<Hold> holds() { return holds; }
    public State state() { return state; }
    public int progress() { return progress; }
    public int totalHolds() { return holds.size(); }
    public int stamina() { return stamina; }
    public int checkpoint() { return checkpoint; }
    public Hold focused() { return focused; }
    public String message() { return message; }

    public void focusAt(float x, float y) {
        if (state == State.COMPLETE || state == State.FALLEN) {
            focused = null;
            return;
        }
        Hold target = holds.get(Math.min(progress, holds.size() - 1));
        float dx = target.x - x;
        float dy = target.y - y;
        focused = (dx * dx + dy * dy) <= FOCUS_RADIUS * FOCUS_RADIUS ? target : null;
        message = focused == null
                ? "Find the next grip with your gaze."
                : "Grip acquired — tap GRAB HOLD.";
    }

    public boolean grab() {
        if (state == State.COMPLETE) {
            message = "Route complete. Great climb.";
            return false;
        }
        if (focused == null) {
            message = "No grip selected. Look directly at a hold first.";
            return false;
        }
        if (stamina < 10) {
            fallToCheckpoint();
            return false;
        }

        state = State.CLIMBING;
        progress++;
        stamina = Math.max(0, stamina - 10);
        focused = null;

        if (progress >= holds.size()) {
            state = State.COMPLETE;
            message = "Summit reached. Route complete.";
            return true;
        }

        if (progress % 4 == 0) {
            checkpoint = progress;
            stamina = Math.min(100, stamina + 25);
            message = "Checkpoint secured. Catch your breath.";
        } else {
            message = "Good grip. Keep climbing.";
        }
        return true;
    }

    public void rest() {
        if (state == State.COMPLETE) return;
        stamina = Math.min(100, stamina + 15);
        if (state == State.FALLEN) state = State.CLIMBING;
        message = "Rested. Stamina recovered.";
    }

    public void restart() {
        progress = checkpoint;
        stamina = Math.max(35, stamina);
        focused = null;
        state = State.CLIMBING;
        message = "Back at checkpoint. Find the next grip.";
    }

    private void fallToCheckpoint() {
        progress = checkpoint;
        stamina = 35;
        focused = null;
        state = State.FALLEN;
        message = "You slipped. Restart from the last checkpoint.";
    }
}
