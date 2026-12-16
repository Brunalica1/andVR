# Aether VR — Stage 1 Android project (0.2.0 camera 6DoF update)

Aether VR is an Android application shell for a phone-based VR platform. This is a staged engineering deliverable, **not a completed commercial VR operating system** and not a custom Android firmware image.

## What is implemented in this stage

- Native Android launcher shell with Home, App Library, Games, and Settings screens.
- Persistent per-app launch preference for the built-in apps (`Open full app` / `Open as launcher`).
- Actual Android media-stream volume control.
- Actual phone orientation tracking using Android's game rotation vector or rotation vector sensor. It is explicitly **3DoF** and never invents positional coordinates.
- Runtime ARCore certification check, shown as a device capability rather than a universal promise.
- An ARCore camera mode with runtime camera permission, install/resume lifecycle, a live GPU camera background, and true camera/IMU visual-inertial 6DoF camera pose reporting.
- Horizontal and vertical plane detection, optional automatic depth mode when supported, anchor-relative position recentering, and tap-to-place session anchors.
- A playable first-pass `The Climb` gaze-to-grab game loop: look at the next hold, grip it, spend stamina, reach checkpoints, recover from slips, and complete the route.
- Unit tests for the climbing game state machine.
- Game slots 2–4 deliberately remain blocked until their original projects are supplied.

## What is not implemented yet

The new ARCore camera mode is a monocular AR preview, not a stereo VR passthrough compositor. It does not yet feed the ARCore pose into a Cardboard stereo renderer or the climbing game camera. Cardboard lens distortion / stereo output, persisted anchors across app sessions (Cloud Anchors or a local persistence layer), hand/controller tracking, 3D floating Android application windows, external browser windows, a production 3D home world, and the full original four-game catalogue remain unimplemented. The climbing slice is a 2D mechanics testbed, not the final high-fidelity 3D climbing game.

The settings screen intentionally does not expose fake IPD, graphics, or stereo-passthrough switches. A software number cannot move physical lenses, and this monocular camera preview is not aligned stereo passthrough. The phone's rear camera must have a clear view of the room; a normal opaque viewer shell may block it, so this tracking mode may need the phone outside the viewer unless the headset is specifically designed with a camera opening.

## Requirements

- Android Studio with Android Gradle Plugin 9.3.0 support.
- JDK 17 or newer (use the JDK version required by the installed Android Gradle Plugin).
- Android SDK Platform 36 and a recent Android build-tools package.
- Internet access during first Gradle sync to resolve ARCore and JUnit dependencies.

No Android SDK, Gradle installation, emulator, or physical Android device was present in the build environment used to prepare this source archive. Therefore no APK is included and an Android build/device test is **not claimed**.

## Open and run

1. Extract the archive.
2. Open the `aether-vr-stage1` folder in Android Studio.
3. Allow Gradle sync and SDK installation if prompted.
4. Run the `app` configuration on an Android device (API 26 or newer).
5. For orientation tracking, use a device with a game rotation vector or rotation vector sensor.
6. ARCore support is optional. Only devices certified by Google and with Google Play Services for AR can provide the ARCore motion-tracking capability.
7. From Home or Settings, open **Camera 6DoF Tracking**. Grant camera permission and install/update Google Play Services for AR if prompted. Move the phone slowly in a well-lit, textured environment. When ARCore reports `TRACKING`, the overlay shows camera position relative to an ARCore origin anchor and the camera rotation quaternion. Tap a detected plane to add a session anchor.

From a terminal with Gradle and the Android SDK installed, run `gradle :app:assembleDebug`. To run the pure gameplay tests from Android Studio, run the `testDebugUnitTest` task.

## Important architecture boundary

A normal Android application cannot replace Android's kernel, system services, display compositor, or default home implementation on arbitrary phones. This project is an immersive launcher/application shell. System-level replacement would require a separately maintained Android Open Source Project (AOSP) build and device-specific bootloader/vendor integration.

## Original games required

The supplied specification identifies `The Climb` but does not include the original project for games 2–4. Import the original project folders, source files, asset bundles, and any build metadata so those games can be identified and rebuilt without replacing their concepts.

## Technology references

- Google Cardboard SDK repository and Android NDK samples: https://github.com/googlevr/cardboard
- Cardboard release history (v1.36.0, 2026-10-14): https://github.com/googlevr/cardboard/releases
- ARCore Android developer overview: https://developers.google.com/ar/develop
- ARCore supported-device list: https://developers.google.com/ar/devices
- ARCore Android setup and optional-vs-required behavior: https://developers.google.com/ar/develop/java/enable-arcore

The camera mode uses ARCore 1.58.0 for the live session, GPU camera texture, 6DoF pose, plane detection and session anchors. Stage 1 retains an optional ARCore install policy so the non-AR launcher continues to work on unsupported devices. The official SDK release notes are at https://developers.google.com/ar/whatsnew-arcore.
