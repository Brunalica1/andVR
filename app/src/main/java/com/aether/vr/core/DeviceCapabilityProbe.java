package com.aether.vr.core;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorManager;

import com.google.ar.core.ArCoreApk;

import java.util.function.Consumer;

/** Device capability report; ARCore support is certified by Google's runtime service. */
public final class DeviceCapabilityProbe {
    private DeviceCapabilityProbe() {}

    public static final class Snapshot {
        public final boolean camera;
        public final boolean gyroscope;
        public final boolean accelerometer;
        public final boolean rotationVector;
        public final boolean arCoreSupported;
        public final String rotationSensorName;

        private Snapshot(boolean camera, boolean gyroscope, boolean accelerometer,
                         boolean rotationVector, boolean arCoreSupported,
                         String rotationSensorName) {
            this.camera = camera;
            this.gyroscope = gyroscope;
            this.accelerometer = accelerometer;
            this.rotationVector = rotationVector;
            this.arCoreSupported = arCoreSupported;
            this.rotationSensorName = rotationSensorName;
        }
    }

    public static void inspect(Activity activity, Consumer<Snapshot> callback) {
        PackageManager pm = activity.getPackageManager();
        SensorManager sm = (SensorManager) activity.getSystemService(Activity.SENSOR_SERVICE);
        boolean camera = pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY);
        boolean gyro = sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE) != null;
        boolean accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null;
        Sensor rotation = sm.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR);
        if (rotation == null) rotation = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        final String rotationName = rotation == null ? "Unavailable" : rotation.getName();
        final boolean rotationAvailable = rotation != null;

        try {
            ArCoreApk.getInstance().checkAvailabilityAsync(activity, availability -> {
                callback.accept(new Snapshot(
                        camera, gyro, accel, rotationAvailable,
                        availability.isSupported(), rotationName));
            });
        } catch (RuntimeException error) {
            callback.accept(new Snapshot(
                    camera, gyro, accel, rotationAvailable, false, rotationName));
        }
    }
}
