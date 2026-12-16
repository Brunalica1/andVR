package com.aether.vr.core;

import android.app.Activity;
import android.opengl.GLES11Ext;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.util.Log;
import android.view.Surface;

import com.google.ar.core.Anchor;
import com.google.ar.core.Camera;
import com.google.ar.core.Coordinates2d;
import com.google.ar.core.Frame;
import com.google.ar.core.HitResult;
import com.google.ar.core.Plane;
import com.google.ar.core.Pose;
import com.google.ar.core.Session;
import com.google.ar.core.TrackingState;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Collection;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/**
 * ARCore camera background and world-pose renderer.
 *
 * ARCore performs visual-inertial odometry (camera feature tracking fused with IMU data).
 * Camera.getPose() therefore supplies a real tracked 6DoF camera pose while TrackingState is
 * TRACKING. This class deliberately never substitutes the phone's gyroscope position estimate.
 */
public final class ArCameraBackgroundRenderer implements GLSurfaceView.Renderer {
    private static final String TAG = "AetherAR";
    private static final float[] QUAD_NDC = {
            -1f, -1f, 1f, -1f,
            -1f, 1f, 1f, 1f
    };
    public interface StatusListener {
        void onStatus(String statusText);
    }

    private final Activity activity;
    private final StatusListener statusListener;
    private final FloatBuffer quadVertices = directFloatBuffer(QUAD_NDC);
    private final FloatBuffer textureCoordinates = directFloatBuffer(new float[8]);
    private final List<Anchor> anchors = new ArrayList<>();
    private volatile Session session;
    private volatile int displayWidth;
    private volatile int displayHeight;
    private volatile int displayRotation = Surface.ROTATION_0;
    private volatile float[] pendingTap;
    private volatile boolean recenterRequested;

    private int cameraTextureId;
    private int program;
    private int positionAttribute;
    private int texCoordAttribute;
    private int textureUniform;
    private volatile boolean cameraTextureBound;
    private long lastStatusTimeMs;
    private Anchor originAnchor;
    private String lastError;

    public ArCameraBackgroundRenderer(Activity activity, StatusListener listener) {
        this.activity = activity;
        this.statusListener = listener;
    }

    public void setSession(Session value) {
        session = value;
        cameraTextureBound = false;
    }

    public void setDisplayRotation(int rotation) {
        displayRotation = rotation;
    }

    public void queueTap(float xPixels, float yPixels) {
        pendingTap = new float[]{xPixels, yPixels};
    }

    public void recenterOrigin() {
        // Anchor creation is deferred to the GL/render thread, alongside Session.update().
        recenterRequested = true;
        publish("Re-centering against the next valid ARCore camera pose…");
    }

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        GLES20.glClearColor(0f, 0f, 0f, 1f);
        program = createProgram(VERTEX_SHADER, FRAGMENT_SHADER);
        positionAttribute = GLES20.glGetAttribLocation(program, "a_Position");
        texCoordAttribute = GLES20.glGetAttribLocation(program, "a_TexCoord");
        textureUniform = GLES20.glGetUniformLocation(program, "sTexture");

        int[] textures = new int[1];
        GLES20.glGenTextures(1, textures, 0);
        cameraTextureId = textures[0];
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, cameraTextureId);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
                GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
                GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
                GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES,
                GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, 0);
        cameraTextureBound = false;
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
        displayWidth = width;
        displayHeight = height;
        GLES20.glViewport(0, 0, width, height);
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
        Session activeSession = session;
        if (activeSession == null || program == 0) {
            publishThrottled("Waiting for ARCore camera session…");
            return;
        }

        try {
            if (!cameraTextureBound) {
                activeSession.setCameraTextureName(cameraTextureId);
                cameraTextureBound = true;
            }

            int rotation = activity.getWindowManager().getDefaultDisplay().getRotation();
            if (rotation != displayRotation) displayRotation = rotation;
            if (displayWidth > 0 && displayHeight > 0) {
                activeSession.setDisplayGeometry(displayRotation, displayWidth, displayHeight);
            }

            Frame frame = activeSession.update();
            Camera camera = frame.getCamera();
            if (frame.getTimestamp() != 0L) {
                drawCamera(frame);
            }

            processPendingTap(frame);
            reportTracking(camera, activeSession);
        } catch (Exception error) {
            lastError = error.getClass().getSimpleName() + ": " + safeMessage(error);
            Log.e(TAG, "ARCore frame update failed", error);
            publishThrottled("ARCore camera error\n" + lastError);
        }
    }

    private void drawCamera(Frame frame) {
        float[] transformedUv = new float[8];
        frame.transformCoordinates2d(
                Coordinates2d.OPENGL_NORMALIZED_DEVICE_COORDINATES,
                QUAD_NDC,
                Coordinates2d.TEXTURE_NORMALIZED,
                transformedUv);
        textureCoordinates.clear();
        textureCoordinates.put(transformedUv).position(0);

        GLES20.glDisable(GLES20.GL_DEPTH_TEST);
        GLES20.glDisable(GLES20.GL_BLEND);
        GLES20.glUseProgram(program);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, cameraTextureId);
        GLES20.glUniform1i(textureUniform, 0);

        quadVertices.position(0);
        GLES20.glEnableVertexAttribArray(positionAttribute);
        GLES20.glVertexAttribPointer(positionAttribute, 2, GLES20.GL_FLOAT,
                false, 0, quadVertices);
        textureCoordinates.position(0);
        GLES20.glEnableVertexAttribArray(texCoordAttribute);
        GLES20.glVertexAttribPointer(texCoordAttribute, 2, GLES20.GL_FLOAT,
                false, 0, textureCoordinates);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
        GLES20.glDisableVertexAttribArray(positionAttribute);
        GLES20.glDisableVertexAttribArray(texCoordAttribute);
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, 0);
    }

    private void reportTracking(Camera camera, Session activeSession) {
        long now = System.currentTimeMillis();
        if (now - lastStatusTimeMs < 250L) return;
        lastStatusTimeMs = now;
        TrackingState state = camera.getTrackingState();
        StringBuilder text = new StringBuilder();
        text.append("CAMERA-BASED 6DoF  ·  ").append(state);

        if (state == TrackingState.TRACKING) {
            Pose pose = camera.getPose();
            if (originAnchor == null || recenterRequested) {
                if (originAnchor != null) originAnchor.detach();
                originAnchor = activeSession.createAnchor(pose);
                recenterRequested = false;
            }
            // Anchor-relative coordinates remain meaningful if ARCore refines its world map.
            boolean originTracking = originAnchor != null
                    && originAnchor.getTrackingState() == TrackingState.TRACKING;
            Pose relativePose = originTracking
                    ? originAnchor.getPose().inverse().compose(pose)
                    : pose;
            float[] relative = relativePose.getTranslation();
            float[] rotation = relativePose.getRotationQuaternion();
            int trackedPlanes = 0;
            Collection<Plane> planes = activeSession.getAllTrackables(Plane.class);
            for (Plane plane : planes) {
                if (plane.getTrackingState() == TrackingState.TRACKING) trackedPlanes++;
            }
            text.append(String.format(Locale.US,
                    "\nΔ position (m)  X %+.3f   Y %+.3f   Z %+.3f",
                    relative[0], relative[1], relative[2]));
            text.append(String.format(Locale.US,
                    "\nrotation quaternion  %.3f  %.3f  %.3f  %.3f",
                    rotation[0], rotation[1], rotation[2], rotation[3]));
            text.append("\ntracked planes  ").append(trackedPlanes)
                    .append("    placed anchors  ").append(anchors.size());
            text.append(originTracking
                    ? "\nOrigin is an ARCore anchor; world-map corrections are accounted for."
                    : "\nReacquiring the origin anchor; pose is temporarily in ARCore world coordinates.");
            text.append("\nMove slowly and keep textured surfaces in view.");
        } else {
            text.append("\n").append(camera.getTrackingFailureReason());
            text.append("\nPoint at a well-lit area with visible texture and move slowly.");
        }
        publish(text.toString());
    }

    private void processPendingTap(Frame frame) {
        float[] tap = pendingTap;
        if (tap == null) return;
        pendingTap = null;
        if (frame.getCamera().getTrackingState() != TrackingState.TRACKING) return;

        try {
            for (HitResult hit : frame.hitTest(tap[0], tap[1])) {
                if (hit.getTrackable() instanceof Plane) {
                    Plane plane = (Plane) hit.getTrackable();
                    if (plane.getTrackingState() == TrackingState.TRACKING
                            && plane.isPoseInPolygon(hit.getHitPose())) {
                        if (anchors.size() >= 12) {
                            Anchor oldest = anchors.remove(0);
                            oldest.detach();
                        }
                        anchors.add(hit.createAnchor());
                        publish("World anchor placed on a detected surface. Session anchors: "
                                + anchors.size());
                        return;
                    }
                }
            }
            publish("No detected plane at that point yet. Scan the surface slowly first.");
        } catch (RuntimeException error) {
            Log.w(TAG, "Could not place world anchor", error);
            publish("Anchor placement failed: " + safeMessage(error));
        }
    }

    private void publishThrottled(String value) {
        long now = System.currentTimeMillis();
        if (now - lastStatusTimeMs < 250L) return;
        lastStatusTimeMs = now;
        publish(value);
    }

    private void publish(String value) {
        if (statusListener != null) statusListener.onStatus(value);
    }

    private static FloatBuffer directFloatBuffer(float[] values) {
        FloatBuffer buffer = ByteBuffer.allocateDirect(values.length * 4)
                .order(ByteOrder.nativeOrder()).asFloatBuffer();
        buffer.put(values).position(0);
        return buffer;
    }

    private static int createProgram(String vertexSource, String fragmentSource) {
        int vertex = compileShader(GLES20.GL_VERTEX_SHADER, vertexSource);
        int fragment = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource);
        int linkedProgram = GLES20.glCreateProgram();
        GLES20.glAttachShader(linkedProgram, vertex);
        GLES20.glAttachShader(linkedProgram, fragment);
        GLES20.glLinkProgram(linkedProgram);
        int[] status = new int[1];
        GLES20.glGetProgramiv(linkedProgram, GLES20.GL_LINK_STATUS, status, 0);
        if (status[0] == 0) {
            String log = GLES20.glGetProgramInfoLog(linkedProgram);
            GLES20.glDeleteProgram(linkedProgram);
            throw new IllegalStateException("Camera shader link failed: " + log);
        }
        GLES20.glDeleteShader(vertex);
        GLES20.glDeleteShader(fragment);
        return linkedProgram;
    }

    private static int compileShader(int type, String source) {
        int shader = GLES20.glCreateShader(type);
        GLES20.glShaderSource(shader, source);
        GLES20.glCompileShader(shader);
        int[] status = new int[1];
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0);
        if (status[0] == 0) {
            String log = GLES20.glGetShaderInfoLog(shader);
            GLES20.glDeleteShader(shader);
            throw new IllegalStateException("Camera shader compile failed: " + log);
        }
        return shader;
    }

    private static String safeMessage(Throwable error) {
        String message = error.getMessage();
        return message == null ? "No additional detail" : message;
    }

    private static final String VERTEX_SHADER =
            "attribute vec4 a_Position;\n" +
            "attribute vec2 a_TexCoord;\n" +
            "varying vec2 v_TexCoord;\n" +
            "void main() { gl_Position = a_Position; v_TexCoord = a_TexCoord; }\n";

    private static final String FRAGMENT_SHADER =
            "#extension GL_OES_EGL_image_external : require\n" +
            "precision mediump float;\n" +
            "uniform samplerExternalOES sTexture;\n" +
            "varying vec2 v_TexCoord;\n" +
            "void main() { gl_FragColor = texture2D(sTexture, v_TexCoord); }\n";
}
