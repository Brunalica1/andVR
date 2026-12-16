# Architecture — Stage 1

```text
MainActivity (Android app shell)
├── Home
├── Camera 6DoF Tracking entry point
├── ArWorldTrackingActivity
│   ├── ARCore install + camera permission lifecycle
│   ├── Live camera preview (GLSurfaceView / external OES texture)
│   ├── Camera world pose (translation + quaternion while TRACKING)
│   ├── Anchor-relative recenter origin
│   ├── Horizontal / vertical plane detection
│   └── Tap-to-place session anchors
├── App Library
├── Games
│   ├── The Climb (gaze/grab vertical slice)
│   └── Slots 2–4 (blocked; original sources not supplied)
└── Settings
    ├── Sensor capability status
    ├── ARCore certification status
    ├── Orientation recenter
    ├── Per-app launch preferences
    └── Android media volume

Core
├── SensorFusionTracker
│   └── Android game rotation vector / rotation vector → yaw + pitch (3DoF only)
└── DeviceCapabilityProbe
    ├── Camera feature
    ├── Gyroscope / accelerometer
    ├── Rotation-vector sensor
    └── ARCore asynchronous availability check

AR camera renderer
└── ArCameraBackgroundRenderer
    ├── ARCore Session.update() on GL render thread
    ├── GPU camera texture (GL_TEXTURE_EXTERNAL_OES)
    ├── Camera.getPose() world-space 6DoF tracking
    ├── ARCore anchor-relative position origin
    ├── Plane hit testing / session anchor placement
    └── Optional ARCore automatic depth mode

Game runtime
└── ClimbGameEngine
    ├── Look-at-target selection
    ├── Explicit grip action
    ├── Stamina
    ├── Checkpoints
    ├── Slip recovery
    └── Route completion
```

## Tracking contract

The app reports rotational sensor tracking separately from ARCore availability. The Android orientation sensors do not provide a stable world-space translation estimate. The Camera 6DoF activity now creates and resumes a real ARCore session, renders ARCore's live camera texture, and reads `Camera.getPose()` only while `TrackingState.TRACKING`. ARCore fuses camera visual features with inertial data to estimate position and orientation. Position is expressed relative to a session origin anchor so ARCore world-map refinements can be followed. Tapped planes can receive session anchors. This establishes camera-based 6DoF in a monocular AR preview; ARCore pose is not yet integrated with Cardboard stereoscopic eye rendering or the climbing game's camera. It is not yet end-to-end 6DoF VR.

## Launch preferences

Preferences are stored in Android `SharedPreferences` under the `launch.<app-id>` keys. `Open as launcher` routes the built-in app entry through the app library. Floating-window mode is not represented as available because Android app embedding / multi-window composition is not implemented.
