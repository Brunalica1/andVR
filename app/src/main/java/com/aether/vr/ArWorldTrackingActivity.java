package com.aether.vr;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.opengl.GLSurfaceView;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.aether.vr.core.ArCameraBackgroundRenderer;
import com.google.ar.core.ArCoreApk;
import com.google.ar.core.Config;
import com.google.ar.core.Session;

/** Live ARCore camera view with camera/IMU visual-inertial 6DoF tracking and surface anchors. */
public final class ArWorldTrackingActivity extends Activity {
    private static final int CAMERA_PERMISSION_REQUEST = 4102;

    private GLSurfaceView surfaceView;
    private ArCameraBackgroundRenderer renderer;
    private TextView statusView;
    private Session session;
    private boolean installRequested;
    private boolean sessionResumed;
    private boolean permissionRequestInFlight;
    private boolean cameraPermissionDenied;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);

        FrameLayout root = new FrameLayout(this);
        surfaceView = new GLSurfaceView(this);
        surfaceView.setEGLContextClientVersion(2);
        surfaceView.setPreserveEGLContextOnPause(true);
        renderer = new ArCameraBackgroundRenderer(this, value -> runOnUiThread(() -> {
            if (statusView != null) statusView.setText(value);
        }));
        surfaceView.setRenderer(renderer);
        surfaceView.setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
        surfaceView.setOnTouchListener((view, event) -> {
            if (event.getAction() == MotionEvent.ACTION_UP) {
                renderer.queueTap(event.getX(), event.getY());
                return true;
            }
            return true;
        });
        root.addView(surfaceView, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout overlay = new LinearLayout(this);
        overlay.setOrientation(LinearLayout.VERTICAL);
        overlay.setPadding(dp(14), dp(14), dp(14), dp(14));
        FrameLayout.LayoutParams overlayParams = new FrameLayout.LayoutParams(-1, -1);
        overlayParams.gravity = Gravity.TOP;
        root.addView(overlay, overlayParams);

        TextView title = new TextView(this);
        title.setText("AETHER  /  CAMERA 6DoF");
        title.setTextColor(0xFF72E8FF);
        title.setTextSize(11);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setLetterSpacing(0.10f);
        title.setPadding(dp(12), dp(10), dp(12), dp(10));
        title.setBackground(panelBackground());
        overlay.addView(title, new LinearLayout.LayoutParams(-1, -2));

        statusView = new TextView(this);
        statusView.setText("Starting ARCore camera session…");
        statusView.setTextColor(Color.WHITE);
        statusView.setTextSize(12);
        statusView.setLineSpacing(dp(3), 1f);
        statusView.setPadding(dp(12), dp(12), dp(12), dp(12));
        statusView.setBackground(panelBackground());
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(-1, -2);
        statusParams.topMargin = dp(8);
        overlay.addView(statusView, statusParams);

        View spacer = new View(this);
        overlay.addView(spacer, new LinearLayout.LayoutParams(1, 0, 1f));

        TextView guidance = new TextView(this);
        guidance.setText("LIVE CAMERA PREVIEW  ·  TAP A DETECTED FLOOR OR TABLE TO PLACE A SESSION ANCHOR\nUse in a safe, open area. This is a monocular AR tracking view, not a stereo headset compositor.");
        guidance.setTextColor(Color.WHITE);
        guidance.setTextSize(11);
        guidance.setLineSpacing(dp(2), 1f);
        guidance.setPadding(dp(12), dp(10), dp(12), dp(10));
        guidance.setBackground(panelBackground());
        overlay.addView(guidance, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button recenter = actionButton("RESET ORIGIN");
        recenter.setOnClickListener(v -> {
            renderer.recenterOrigin();
            Toast.makeText(this, "6DoF position origin reset", Toast.LENGTH_SHORT).show();
        });
        Button exit = actionButton("EXIT CAMERA");
        exit.setOnClickListener(v -> finish());
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, dp(48), 1f);
        half.rightMargin = dp(6);
        actions.addView(recenter, half);
        LinearLayout.LayoutParams otherHalf = new LinearLayout.LayoutParams(0, dp(48), 1f);
        otherHalf.leftMargin = dp(6);
        actions.addView(exit, otherHalf);
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(-1, -2);
        actionParams.topMargin = dp(8);
        overlay.addView(actions, actionParams);

        setContentView(root);
        applyImmersiveMode();
    }

    @Override
    protected void onResume() {
        super.onResume();
        startArIfReady();
    }

    private void startArIfReady() {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            setStatus("Camera permission is required for visual-inertial 6DoF tracking.");
            if (!permissionRequestInFlight && !cameraPermissionDenied) {
                permissionRequestInFlight = true;
                requestPermissions(new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION_REQUEST);
            }
            return;
        }

        try {
            if (session == null) {
                ArCoreApk.InstallStatus installStatus = ArCoreApk.getInstance()
                        .requestInstall(this, !installRequested);
                if (installStatus == ArCoreApk.InstallStatus.INSTALL_REQUESTED) {
                    installRequested = true;
                    setStatus("Install Google Play Services for AR, then return to Aether.");
                    return;
                }

                session = new Session(this);
                Config config = new Config(session);
                config.setUpdateMode(Config.UpdateMode.BLOCKING);
                config.setPlaneFindingMode(Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL);
                config.setFocusMode(Config.FocusMode.AUTO);
                if (session.isDepthModeSupported(Config.DepthMode.AUTOMATIC)) {
                    config.setDepthMode(Config.DepthMode.AUTOMATIC);
                } else {
                    config.setDepthMode(Config.DepthMode.DISABLED);
                }
                session.configure(config);
            }

            if (!sessionResumed) {
                session.resume();
                sessionResumed = true;
            }
            renderer.setSession(session);
            surfaceView.onResume();
            setStatus("ARCore active. Move the camera slowly to initialize world tracking.");
        } catch (Exception error) {
            if (session != null && !sessionResumed) {
                session.close();
                session = null;
            }
            setStatus("Could not start ARCore: " + error.getClass().getSimpleName()
                    + " — " + (error.getMessage() == null ? "No details" : error.getMessage()));
            Toast.makeText(this, "ARCore could not start on this device", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onPause() {
        if (surfaceView != null) surfaceView.onPause();
        if (session != null && sessionResumed) {
            session.pause();
            sessionResumed = false;
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (renderer != null) renderer.setSession(null);
        if (session != null) {
            session.close();
            session = null;
        }
        super.onDestroy();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_REQUEST) {
            permissionRequestInFlight = false;
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startArIfReady();
            } else {
                cameraPermissionDenied = true;
                setStatus("Camera permission denied. Camera-based 6DoF cannot run without it.");
                Toast.makeText(this, "Camera permission is required for AR tracking", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) applyImmersiveMode();
    }

    private void applyImmersiveMode() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }

    private void setStatus(String value) {
        if (statusView != null) statusView.setText(value);
    }

    private Button actionButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(11);
        button.setTextColor(0xFF70E8FF);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setAllCaps(false);
        button.setBackground(panelBackground());
        return button;
    }

    private GradientDrawable panelBackground() {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(0xD9111A2A);
        drawable.setCornerRadius(dp(14));
        drawable.setStroke(dp(1), 0xAA70E8FF);
        return drawable;
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
