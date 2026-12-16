package com.aether.vr;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Space;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import com.aether.vr.core.DeviceCapabilityProbe;
import com.aether.vr.core.SensorFusionTracker;
import com.aether.vr.game.climb.ClimbGameEngine;

import java.util.Locale;

/** Aether VR Stage 1: Android launcher shell, capability diagnostics, and a gaze-grab game slice. */
public final class MainActivity extends Activity {
    private static final String PREFS = "aether_preferences";
    private static final int BG = 0xFF070B14;
    private static final int SURFACE = 0xFF111A2A;
    private static final int SURFACE_ALT = 0xFF18243A;
    private static final int TEXT = 0xFFF2F7FF;
    private static final int MUTED = 0xFF9BAAC0;
    private static final int CYAN = 0xFF70E8FF;
    private static final int PURPLE = 0xFF9A8CFF;
    private static final int GREEN = 0xFF72E0B0;
    private static final int ORANGE = 0xFFFFC078;

    private SharedPreferences prefs;
    private SensorFusionTracker tracker;
    private DeviceCapabilityProbe.Snapshot capabilities;
    private LinearLayout page;
    private ClimbCanvasView climbView;
    private String currentScreen = "home";

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        tracker = new SensorFusionTracker(this);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        renderHome();
        DeviceCapabilityProbe.inspect(this, snapshot -> {
            capabilities = snapshot;
            if ("home".equals(currentScreen)) renderHome();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        tracker.start();
    }

    @Override
    protected void onPause() {
        tracker.stop();
        super.onPause();
    }

    @Override
    public void onBackPressed() {
        if ("climb".equals(currentScreen)) renderGames();
        else if (!"home".equals(currentScreen)) renderHome();
        else super.onBackPressed();
    }

    private void beginPage(String screen, String eyebrow, String title, String subtitle) {
        currentScreen = screen;
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(18), dp(20), dp(28));
        scroll.addView(page, new ScrollView.LayoutParams(-1, -2));
        setContentView(scroll);

        TextView brand = text("AETHER   /   SPATIAL OS", 11, CYAN, true);
        brand.setLetterSpacing(0.12f);
        page.addView(brand);
        addGap(16);
        TextView small = text(eyebrow.toUpperCase(Locale.ROOT), 10, PURPLE, true);
        small.setLetterSpacing(0.16f);
        page.addView(small);
        TextView heading = text(title, 30, TEXT, true);
        heading.setPadding(0, dp(5), 0, dp(3));
        page.addView(heading);
        TextView detail = text(subtitle, 13, MUTED, false);
        detail.setLineSpacing(dp(2), 1f);
        page.addView(detail);
        addGap(18);
    }

    private void renderHome() {
        beginPage("home", "System / Stage 01", "Your space,\nreimagined.",
                "Aether is running in Android app mode. Spatial hardware is detected at runtime.");

        LinearLayout status = panel();
        status.addView(text("DEVICE READINESS", 10, MUTED, true));
        addGapTo(status, 9);
        addStatusRow(status, "ROTATIONAL TRACKING", tracker.isAvailable() ? "READY · 3DoF" : "NOT AVAILABLE",
                tracker.isAvailable() ? GREEN : ORANGE);
        addStatusRow(status, "ARCORE WORLD TRACKING", arStatus(), arColor());
        addStatusRow(status, "CAMERA 6DoF PIPELINE", "MONOCULAR AR MODE ADDED", CYAN);
        addStatusRow(status, "STEREO / LENS CORRECTION", "CARDBOARD INTEGRATION PENDING", ORANGE);
        page.addView(status);
        addGap(14);

        TextView section = text("QUICK LAUNCH", 11, MUTED, true);
        section.setLetterSpacing(0.13f);
        page.addView(section);
        addGap(8);
        addActionCard("CAMERA 6DoF TRACKING", "Live camera passthrough · ARCore position + rotation · plane anchors", CYAN,
                () -> startActivity(new Intent(this, ArWorldTrackingActivity.class)));
        addGap(8);
        addActionCard("THE CLIMB", "Gaze-to-grab climbing mechanics · playable slice", CYAN,
                () -> openGame("climb"));
        addGap(8);
        addActionCard("APPLICATION LIBRARY", "Built-in apps and per-app launch preferences", PURPLE,
                this::renderLauncher);
        addGap(8);
        addActionCard("SYSTEM SETTINGS", "Tracking diagnostics, recentering, and device controls", GREEN,
                this::renderSettings);
        addGap(14);

        LinearLayout quick = panel();
        quick.addView(text("QUICK CONTROLS", 10, MUTED, true));
        addGapTo(quick, 8);
        addStatusRow(quick, "HEADSET RECENTER", "3DoF ORIENTATION", CYAN);
        Button recenter = makeButton("RECENTER VIEW", CYAN, SURFACE_ALT);
        recenter.setOnClickListener(v -> {
            tracker.recenter();
            Toast.makeText(this, "Orientation reference reset", Toast.LENGTH_SHORT).show();
        });
        quick.addView(recenter, matchWrap());
        addGapTo(quick, 8);
        TextView passthrough = text("Open CAMERA 6DoF TRACKING to start the live ARCore camera, visual-inertial positional tracking, and plane-anchor placement. This mode is a monocular AR preview; stereo Cardboard output is still pending.", 12, MUTED, false);
        passthrough.setLineSpacing(dp(2), 1f);
        quick.addView(passthrough);
        page.addView(quick);
        addGap(18);
        page.addView(text("AETHER VR  ·  0.2.0-CAMERA-6DoF  ·  ANDROID", 10, 0xFF60728C, true));
    }

    private void renderLauncher() {
        beginPage("launcher", "Applications", "App library", "Choose an app and set how Aether should launch it.");
        addActionCard("THE CLIMB", "Playable gaze-to-grab vertical slice", CYAN,
                () -> openGame("climb"));
        addGap(10);
        addActionCard("SETTINGS", "Aether system settings", GREEN, this::renderSettings);
        addGap(10);
        addDisabledCard("SPATIAL BROWSER", "External web content in movable spatial windows is not implemented yet.");
        addGap(10);
        addDisabledCard("MEDIA SPACE", "No media player is bundled in this stage.");
        addGap(18);
        addSectionTitle("PER-APP LAUNCH BEHAVIOUR");
        addLaunchPreference("The Climb", "climb");
        addLaunchPreference("Settings", "settings");
        addBackButton();
    }

    private void renderGames() {
        beginPage("games", "Game library", "Choose your ascent.", "The original project contains four games, but only The Climb is named in the supplied brief.");
        addActionCard("THE CLIMB", "Original gaze-to-identify-grips mechanic · Stage 1 playable slice", CYAN,
                () -> openGame("climb"));
        addGap(10);
        addDisabledCard("ORIGINAL GAME 02", "Waiting for the original project so its identity and mechanics can be preserved.");
        addGap(10);
        addDisabledCard("ORIGINAL GAME 03", "Waiting for the original project so its identity and mechanics can be preserved.");
        addGap(10);
        addDisabledCard("ORIGINAL GAME 04", "Waiting for the original project so its identity and mechanics can be preserved.");
        addGap(18);
        addBackButton();
    }

    private void renderSettings() {
        beginPage("settings", "System configuration", "Settings", "Only controls that have an effect in this build are exposed here.");

        LinearLayout tracking = panel();
        tracking.addView(text("TRACKING & CALIBRATION", 10, MUTED, true));
        addGapTo(tracking, 8);
        addStatusRow(tracking, "ROTATION SENSOR", tracker.sensorName(), tracker.isAvailable() ? GREEN : ORANGE);
        addStatusRow(tracking, "TRACKING MODE", tracker.isAvailable() ? "ORIENTATION ONLY · 3DoF" : "UNAVAILABLE",
                tracker.isAvailable() ? CYAN : ORANGE);
        addStatusRow(tracking, "ARCORE", arStatus(), arColor());
        addStatusRow(tracking, "CAMERA 6DoF", "MONOCULAR AR PREVIEW", CYAN);
        Button openCameraTracking = makeButton("OPEN CAMERA 6DoF TRACKING", CYAN, SURFACE_ALT);
        openCameraTracking.setOnClickListener(v ->
                startActivity(new Intent(this, ArWorldTrackingActivity.class)));
        tracking.addView(openCameraTracking, matchWrap());
        addGapTo(tracking, 8);
        Button recenter = makeButton("RECENTER ORIENTATION", CYAN, SURFACE_ALT);
        recenter.setOnClickListener(v -> {
            tracker.recenter();
            Toast.makeText(this, "Orientation reference reset", Toast.LENGTH_SHORT).show();
        });
        tracking.addView(recenter, matchWrap());
        TextView note = text("Camera mode now starts an ARCore session, renders its live camera texture, and reads the camera's tracked world-space pose. Position is valid only while ARCore reports TRACKING. Stereo headset rendering is not part of this camera preview.", 12, MUTED, false);
        note.setPadding(0, dp(8), 0, 0);
        note.setLineSpacing(dp(2), 1f);
        tracking.addView(note);
        page.addView(tracking);
        addGap(12);

        LinearLayout calibration = panel();
        calibration.addView(text("VIEWER CALIBRATION", 10, MUTED, true));
        addGapTo(calibration, 8);
        calibration.addView(text("Cardboard viewer profile / lens distortion", 14, TEXT, true));
        calibration.addView(text("Not available until the official Cardboard SDK pipeline is linked. A software slider would not physically move phone lenses, so no fake IPD control is shown.", 12, MUTED, false));
        page.addView(calibration);
        addGap(12);

        LinearLayout appModes = panel();
        appModes.addView(text("APP LAUNCH MODES", 10, MUTED, true));
        addGapTo(appModes, 8);
        addLaunchPreference("The Climb", "climb");
        addLaunchPreference("Settings", "settings");
        appModes.addView(text("Floating windows are not enabled in Stage 1. Launch preferences are persisted and OPEN AS A LAUNCHER routes to the app library.", 12, MUTED, false));
        page.addView(appModes);
        addGap(12);

        LinearLayout audio = panel();
        audio.addView(text("SYSTEM MEDIA VOLUME", 10, MUTED, true));
        addGapTo(audio, 5);
        AudioManager manager = (AudioManager) getSystemService(AUDIO_SERVICE);
        SeekBar volume = new SeekBar(this);
        int max = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        volume.setMax(max);
        volume.setProgress(manager.getStreamVolume(AudioManager.STREAM_MUSIC));
        volume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                if (fromUser) manager.setStreamVolume(AudioManager.STREAM_MUSIC, value, 0);
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        audio.addView(volume, matchWrap());
        audio.addView(text("Adjusts Android media-stream volume on this device.", 11, MUTED, false));
        page.addView(audio);
        addGap(18);
        addBackButton();
    }

    private void openGame(String gameId) {
        if ("launcher".equals(prefs.getString("launch." + gameId, "full"))) {
            renderLauncher();
            return;
        }
        renderClimb();
    }

    private void renderClimb() {
        beginPage("climb", "Game 01 / Original concept retained", "THE CLIMB", "Look at a grip to acquire it, then use GRAB HOLD. The current slice uses head orientation + gaze and a screen action; it does not claim hand tracking.");
        tracker.recenter();
        climbView = new ClimbCanvasView(this, tracker);
        LinearLayout.LayoutParams sceneParams = new LinearLayout.LayoutParams(-1, dp(390));
        sceneParams.bottomMargin = dp(12);
        page.addView(climbView, sceneParams);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button grab = makeButton("GRAB HOLD", CYAN, SURFACE_ALT);
        Button rest = makeButton("REST", GREEN, SURFACE_ALT);
        Button restart = makeButton("RESTART", ORANGE, SURFACE_ALT);
        grab.setOnClickListener(v -> {
            if (climbView.grab()) {
                if (climbView.engine().state() == ClimbGameEngine.State.COMPLETE) {
                    Toast.makeText(this, "Summit reached!", Toast.LENGTH_LONG).show();
                }
            }
            climbView.invalidate();
        });
        rest.setOnClickListener(v -> { climbView.engine().rest(); climbView.invalidate(); });
        restart.setOnClickListener(v -> { climbView.engine().restart(); climbView.invalidate(); });
        actions.addView(grab, new LinearLayout.LayoutParams(0, dp(48), 1f));
        LinearLayout.LayoutParams second = new LinearLayout.LayoutParams(0, dp(48), 0.65f);
        second.leftMargin = dp(7);
        actions.addView(rest, second);
        LinearLayout.LayoutParams third = new LinearLayout.LayoutParams(0, dp(48), 0.8f);
        third.leftMargin = dp(7);
        actions.addView(restart, third);
        page.addView(actions);
        addGap(12);
        TextView mechanics = text("MECHANICS IN THIS SLICE\n• Look-to-identify the next grip\n• Explicit grip action\n• Stamina cost and checkpoints\n• Slip recovery and route completion\n\nNot yet included: hand/controller tracking, production 3D rock assets, realistic rope/weight physics, weather, or multi-level campaign.", 12, MUTED, false);
        mechanics.setLineSpacing(dp(3), 1f);
        page.addView(mechanics);
        addGap(16);
        addBackButton();
    }

    private class ClimbCanvasView extends View {
        private final SensorFusionTracker headTracker;
        private final ClimbGameEngine engine = new ClimbGameEngine();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float manualX = 0.5f;
        private float manualY = 0.5f;
        private boolean manualLook;
        private long lastFrame;

        ClimbCanvasView(Context context, SensorFusionTracker tracker) {
            super(context);
            headTracker = tracker;
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            setOnTouchListener((v, event) -> {
                if (event.getAction() == MotionEvent.ACTION_DOWN || event.getAction() == MotionEvent.ACTION_MOVE) {
                    manualLook = true;
                    manualX = clamp(event.getX() / Math.max(1f, getWidth()), 0.03f, 0.97f);
                    manualY = clamp(event.getY() / Math.max(1f, getHeight()), 0.06f, 0.94f);
                    invalidate();
                    return true;
                }
                return true;
            });
        }

        ClimbGameEngine engine() { return engine; }

        boolean grab() {
            updateFocus();
            return engine.grab();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;

            p.setShader(new LinearGradient(0, 0, 0, h, 0xFF10243B, 0xFF060B14, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, p);
            p.setShader(null);

            // Distant alpine ridge layers.
            drawMountain(canvas, w, h, 0.68f, 0xFF253E55, 0.43f);
            drawMountain(canvas, w, h, 0.78f, 0xFF1A3045, 0.56f);
            drawCliff(canvas, w, h);
            drawAtmosphere(canvas, w, h);

            for (ClimbGameEngine.Hold hold : engine.holds()) {
                float x = hold.x * w;
                float y = hold.y * h;
                boolean current = hold.id == engine.progress();
                boolean focused = current && isFocused(hold);
                p.setColor(focused ? 0xFF7BF0FF : (current ? 0xFFDAE8EF : 0xFF5C7184));
                p.setStyle(Paint.Style.FILL);
                canvas.drawCircle(x, y, focused ? dpF(10) : dpF(7), p);
                p.setColor(focused ? 0xAA70E8FF : 0x665F90A8);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dpF(focused ? 3 : 1.5f));
                canvas.drawCircle(x, y, dpF(focused ? 16 : 11), p);
                p.setStyle(Paint.Style.FILL);
            }

            float lx = lookX(w);
            float ly = lookY(h);
            p.setColor(0xFF70E8FF);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dpF(2));
            canvas.drawCircle(lx, ly, dpF(12), p);
            canvas.drawLine(lx - dpF(18), ly, lx - dpF(7), ly, p);
            canvas.drawLine(lx + dpF(7), ly, lx + dpF(18), ly, p);
            canvas.drawLine(lx, ly - dpF(18), lx, ly - dpF(7), p);
            canvas.drawLine(lx, ly + dpF(7), lx, ly + dpF(18), p);
            p.setStyle(Paint.Style.FILL);

            drawHud(canvas, w, h);
            updateFocus();
            postInvalidateDelayed(70);
        }

        private void drawMountain(Canvas c, float w, float h, float baseY, int color, float heightScale) {
            Path path = new Path();
            path.moveTo(0, h * baseY);
            path.lineTo(w * 0.12f, h * (baseY - 0.19f * heightScale));
            path.lineTo(w * 0.21f, h * (baseY - 0.06f));
            path.lineTo(w * 0.39f, h * (baseY - 0.26f * heightScale));
            path.lineTo(w * 0.53f, h * (baseY - 0.08f));
            path.lineTo(w * 0.69f, h * (baseY - 0.22f * heightScale));
            path.lineTo(w, h * (baseY - 0.03f));
            path.lineTo(w, h);
            path.lineTo(0, h);
            path.close();
            p.setColor(color);
            c.drawPath(path, p);
        }

        private void drawCliff(Canvas c, float w, float h) {
            Path cliff = new Path();
            cliff.moveTo(w * 0.18f, h * 0.16f);
            cliff.lineTo(w * 0.55f, h * 0.04f);
            cliff.lineTo(w * 0.83f, h * 0.10f);
            cliff.lineTo(w, h * 0.22f);
            cliff.lineTo(w, h);
            cliff.lineTo(w * 0.30f, h);
            cliff.lineTo(w * 0.22f, h * 0.67f);
            cliff.lineTo(w * 0.29f, h * 0.42f);
            cliff.close();
            p.setShader(new LinearGradient(w * 0.35f, 0, w, h, 0xFF596B76, 0xFF1A2735, Shader.TileMode.CLAMP));
            c.drawPath(cliff, p);
            p.setShader(null);
            p.setColor(0x335CE0FF);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dpF(2));
            c.drawLine(w * 0.57f, h * 0.10f, w * 0.42f, h * 0.48f, p);
            c.drawLine(w * 0.42f, h * 0.48f, w * 0.51f, h * 0.78f, p);
            p.setStyle(Paint.Style.FILL);
        }

        private void drawAtmosphere(Canvas c, float w, float h) {
            p.setShader(new LinearGradient(0, h * 0.35f, 0, h * 0.72f,
                    0x0038A9CE, 0x5538A9CE, Shader.TileMode.CLAMP));
            c.drawRect(0, h * 0.3f, w, h * 0.76f, p);
            p.setShader(null);
        }

        private void drawHud(Canvas c, float w, float h) {
            p.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            p.setTextSize(dpF(11));
            p.setColor(0xFFEAF7FF);
            c.drawText("ROUTE 01  ·  NORTH FACE", dpF(14), dpF(24), p);
            p.setTextSize(dpF(10));
            p.setColor(0xFF9CB2C9);
            c.drawText("GRIPS  " + engine.progress() + " / " + engine.totalHolds(), dpF(14), dpF(43), p);
            float barX = dpF(14), barY = dpF(54), barW = w - dpF(28);
            p.setColor(0x663B526B);
            c.drawRoundRect(barX, barY, barX + barW, barY + dpF(6), dpF(3), dpF(3), p);
            p.setColor(engine.stamina() <= 25 ? 0xFFFF9A73 : 0xFF71E0B4);
            c.drawRoundRect(barX, barY, barX + barW * engine.stamina() / 100f, barY + dpF(6), dpF(3), dpF(3), p);
            p.setTextSize(dpF(10));
            p.setColor(0xFFDBE8F4);
            c.drawText("STAMINA " + engine.stamina() + "%", barX, barY + dpF(22), p);

            p.setTextSize(dpF(11));
            p.setColor(0xFFEAF7FF);
            String status = engine.message();
            c.drawText(status, dpF(14), h - dpF(16), p);
        }

        private void updateFocus() {
            if (engine.state() == ClimbGameEngine.State.COMPLETE) return;
            float nx = lookX(Math.max(1, getWidth())) / Math.max(1f, getWidth());
            float ny = lookY(Math.max(1, getHeight())) / Math.max(1f, getHeight());
            engine.focusAt(nx, ny);
        }

        private boolean isFocused(ClimbGameEngine.Hold hold) {
            float nx = lookX(Math.max(1, getWidth())) / Math.max(1f, getWidth());
            float ny = lookY(Math.max(1, getHeight())) / Math.max(1f, getHeight());
            float dx = nx - hold.x, dy = ny - hold.y;
            return dx * dx + dy * dy < 0.105f * 0.105f;
        }

        private float lookX(float w) {
            float normalized = manualLook ? manualX : 0.5f + headTracker.yawDeltaDegrees() / 100f;
            return clamp(normalized, 0.03f, 0.97f) * w;
        }

        private float lookY(float h) {
            float normalized = manualLook ? manualY : 0.50f - headTracker.pitchDeltaDegrees() / 95f;
            return clamp(normalized, 0.07f, 0.93f) * h;
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            return super.onTouchEvent(event);
        }
    }

    private void addLaunchPreference(String title, String id) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, dp(7), 0, dp(7));
        row.addView(text(title, 14, TEXT, true));
        Spinner spinner = new Spinner(this);
        String[] options = {"Open full app", "Open as launcher"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, options);
        spinner.setAdapter(adapter);
        String selected = prefs.getString("launch." + id, "full");
        spinner.setSelection("launcher".equals(selected) ? 1 : 0);
        spinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long itemId) {
                prefs.edit().putString("launch." + id, position == 1 ? "launcher" : "full").apply();
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });
        row.addView(spinner, matchWrap());
        page.addView(row);
    }

    private void addActionCard(String title, String description, int accent, Runnable action) {
        LinearLayout card = panel();
        card.setOrientation(LinearLayout.HORIZONTAL);
        View stripe = new View(this);
        stripe.setBackgroundColor(accent);
        card.addView(stripe, new LinearLayout.LayoutParams(dp(3), -1));
        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(dp(13), dp(3), 0, dp(3));
        inner.addView(text(title, 14, TEXT, true));
        TextView desc = text(description, 12, MUTED, false);
        desc.setPadding(0, dp(4), 0, 0);
        inner.addView(desc);
        card.addView(inner, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView arrow = text("OPEN  ›", 10, accent, true);
        card.addView(arrow, new LinearLayout.LayoutParams(-2, -1));
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setOnClickListener(v -> action.run());
        card.setBackground(round(SURFACE, 18, 0xFF25354B, 1));
        page.addView(card, matchWrap());
        card.setPadding(dp(14), dp(15), dp(14), dp(15));
    }

    private void addDisabledCard(String title, String description) {
        LinearLayout card = panel();
        card.setAlpha(0.62f);
        card.addView(text(title + "  ·  LOCKED", 13, 0xFFB7C4D5, true));
        TextView desc = text(description, 12, MUTED, false);
        desc.setPadding(0, dp(5), 0, 0);
        card.addView(desc);
        page.addView(card);
    }

    private void addStatusRow(LinearLayout parent, String label, String value, int color) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(5), 0, dp(5));
        TextView left = text(label, 10, MUTED, true);
        row.addView(left, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView right = text(value, 10, color, true);
        right.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        row.addView(right);
        parent.addView(row);
    }

    private void addSectionTitle(String title) {
        TextView t = text(title, 10, MUTED, true);
        t.setLetterSpacing(0.13f);
        page.addView(t);
        addGap(6);
    }

    private void addBackButton() {
        Button back = makeButton("←  BACK TO HOME", TEXT, SURFACE_ALT);
        back.setOnClickListener(v -> renderHome());
        page.addView(back, matchWrap());
    }

    private LinearLayout panel() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(15), dp(14), dp(15), dp(14));
        layout.setBackground(round(SURFACE, 17, 0xFF25354B, 1));
        return layout;
    }

    private Button makeButton(String label, int textColor, int background) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextColor(textColor);
        button.setTextSize(11);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        button.setAllCaps(false);
        button.setLetterSpacing(0.04f);
        button.setBackground(round(background, 13, 0xFF31445C, 1));
        button.setPadding(dp(12), dp(8), dp(12), dp(8));
        return button;
    }

    private TextView text(String value, int sizeSp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(sizeSp);
        t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        return t;
    }

    private GradientDrawable round(int fill, int radiusDp, int stroke, int strokeDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radiusDp));
        if (strokeDp > 0) d.setStroke(dp(strokeDp), stroke);
        return d;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(-1, -2);
    }

    private void addGap(int dp) {
        Space space = new Space(this);
        page.addView(space, new LinearLayout.LayoutParams(1, dp(dp)));
    }

    private void addGapTo(LinearLayout parent, int dp) {
        Space space = new Space(this);
        parent.addView(space, new LinearLayout.LayoutParams(1, dp(dp)));
    }

    private String arStatus() {
        if (capabilities == null) return "CHECKING DEVICE…";
        return capabilities.arCoreSupported ? "SUPPORTED · SESSION CAN START" : "NOT CERTIFIED / UNAVAILABLE";
    }

    private int arColor() {
        return capabilities != null && capabilities.arCoreSupported ? GREEN : ORANGE;
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private float dpF(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
