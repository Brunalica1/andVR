# Project status — 2026-12-16

## Delivered in source
- Android app shell and navigation screens
- Persistent launch preferences
- Android media volume control
- Sensor-backed 3DoF orientation tracker and recenter
- ARCore certification check
- ARCore session lifecycle with runtime camera permission and Play Services for AR install flow
- Live camera preview rendered through an OpenGL external OES texture
- Camera/IMU visual-inertial 6DoF pose sampling while ARCore tracking state is `TRACKING`
- Anchor-relative pose origin / recenter and tap-to-place horizontal/vertical plane anchors
- Optional ARCore automatic depth mode when supported
- `The Climb` gaze-to-grab game mechanics slice
- Game catalog with unknown original games blocked, not replaced
- Unit tests and architecture / feature documentation

## Verified in this environment
- `ClimbGameEngine.java` compiles with `javac -Xlint:all`
- Smoke test passes: gaze selection, nine grips, checkpoint advancement, route completion
- `games.json`, Android manifest, and styles XML parse successfully
- ARCore renderer/activity source reviewed against the current official ARCore Java API (session, camera texture, frame transforms, camera pose, plane hit tests, anchors)

## Not verified here
- Android Gradle project sync / APK compilation (Android SDK and Gradle unavailable)
- UI compilation against Android SDK
- ARCore session and camera tracking on a certified physical phone
- Camera texture orientation, tracking quality, and thermal performance on target devices
- Cardboard stereo viewer rendering / lens distortion
- ARCore pose integrated into a stereoscopic VR renderer or The Climb game camera
- Any headset/device performance or safety validation

## Important 6DoF boundary
The source now includes an actual ARCore camera session and monocular live-camera preview. During `TrackingState.TRACKING`, the renderer reads `Camera.getPose()` (translation in meters plus quaternion rotation), uses an ARCore origin anchor for relative position, detects planes, and can place session anchors. This is camera/IMU visual-inertial tracking, not gyroscope-only simulated position. It is not yet a headset-ready stereo VR compositor, and its behavior has not been run on a physical supported phone in this environment. A standard opaque phone viewer can also block the rear camera; use a camera-accessible viewer or remove the phone from the viewer for this AR tracking screen.

## Blocking input
Provide the original project for games 2–4 (and the original project for The Climb if its source differs from the specification) before those games can be faithfully rebuilt.
