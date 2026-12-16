# Feature matrix

| Area | Stage 1 status | Notes |
|---|---|---|
| Android app shell | Implemented | Not an AOSP firmware / system image |
| Home / app library / settings | Implemented | Native Android UI |
| App launch preference | Implemented | Full app or launcher for built-in apps |
| System media volume | Implemented | Uses Android AudioManager |
| Phone orientation | Implemented | Sensor-backed 3DoF |
| ARCore availability detection | Implemented | Device certification check |
| ARCore live camera session | Implemented in source | Runtime install + camera permission; physical-device QA pending |
| Camera-based 6DoF pose | Implemented in camera mode | `Camera.getPose()` while `TrackingState.TRACKING`; device QA pending |
| Camera passthrough | Monocular preview implemented | GPU external-OES camera background; not stereo headset passthrough |
| Plane detection / session anchors | Implemented in camera mode | Horizontal + vertical plane detection; tap-to-place; session lifetime only |
| Automatic depth | Conditional | Enabled only when `Session.isDepthModeSupported(AUTOMATIC)` is true |
| Cardboard stereo + lens correction | Not integrated | Required for headset-ready binocular VR |
| Persistent spatial anchors | Not implemented | Cloud/local persistence not wired |
| Spatial multitasking / external app windows | Not implemented | Requires an actual app/window compositor strategy |
| The Climb gaze-to-grab mechanic | Implemented as a slice | 2D mechanics harness; no hand tracking / production 3D content |
| Other original games | Blocked | Original source projects not supplied |
| Device APK / hardware test | Not performed | Build tools and device unavailable in this environment |
