package com.aether.vr.core;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

/**
 * Orientation-only phone head tracker. This is deliberately labelled 3DoF:
 * it does not estimate or fabricate position. ARCore is the separate 6DoF path.
 */
public final class SensorFusionTracker implements SensorEventListener {
    private final SensorManager sensorManager;
    private final Sensor rotationSensor;
    private final float[] rotationMatrix = new float[9];
    private final float[] orientation = new float[3];

    private volatile float yawDegrees;
    private volatile float pitchDegrees;
    private volatile float recenterYaw;
    private volatile float recenterPitch;
    private volatile boolean running;

    public SensorFusionTracker(Context context) {
        sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        Sensor gameVector = sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR);
        rotationSensor = gameVector != null
                ? gameVector
                : sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
    }

    public boolean isAvailable() {
        return rotationSensor != null;
    }

    public String sensorName() {
        return rotationSensor == null ? "Unavailable" : rotationSensor.getName();
    }

    public void start() {
        if (rotationSensor == null || running) return;
        running = sensorManager.registerListener(
                this, rotationSensor, SensorManager.SENSOR_DELAY_GAME);
    }

    public void stop() {
        if (!running) return;
        sensorManager.unregisterListener(this, rotationSensor);
        running = false;
    }

    public void recenter() {
        recenterYaw = yawDegrees;
        recenterPitch = pitchDegrees;
    }

    public float yawDeltaDegrees() {
        return wrapDegrees(yawDegrees - recenterYaw);
    }

    public float pitchDeltaDegrees() {
        return pitchDegrees - recenterPitch;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() != rotationSensor.getType()) return;
        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values);
        SensorManager.getOrientation(rotationMatrix, orientation);
        yawDegrees = (float) Math.toDegrees(orientation[0]);
        pitchDegrees = (float) Math.toDegrees(orientation[1]);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Accuracy is surfaced by Android diagnostics; no synthetic correction is applied.
    }

    private static float wrapDegrees(float value) {
        while (value > 180f) value -= 360f;
        while (value < -180f) value += 360f;
        return value;
    }
}
