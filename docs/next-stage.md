# Next engineering stages

1. **Viewer rendering:** integrate the upstream Google Cardboard Android NDK SDK (do not hand-roll lens distortion), validate viewer-profile configuration and stereoscopic eye buffers, and measure frame pacing on actual phone/viewer combinations.
2. **ARCore pose into VR:** feed the now-available ARCore camera pose into a Cardboard stereo camera rig and the climbing game's view transform. Keep the 3DoF fallback explicit when ARCore is unavailable.
3. **Stereo passthrough composition:** the app now has a monocular live camera preview; implement a correctly calibrated camera background in each eye's view. Verify latency, rolling-shutter behavior, thermal throttling, and whether the viewer's optical path permits safe use. Do not equate the current camera preview with aligned stereo passthrough.
4. **3D home + windows:** select a real renderer/window model, render spatial panels, implement grab/reposition/resize using supported input, and only show external application content where Android integration permits it.
5. **The Climb production build:** replace the Stage 1 canvas harness with 3D mountain assets, physics, audio, level data, and tracked input while retaining gaze-to-identify-grips.
6. **Games 2–4:** only begin after importing the original projects and extracting their names, game loops, input models, assets, and dependencies.
7. **QA / delivery:** establish a device matrix; measure frame time, motion-to-photon latency, tracking stability, thermal behavior, battery use, and crash-free sessions; then produce signed APK/AAB outputs.

## Device constraints

Cardboard supplies phone-viewer stereo and viewer interaction, while ARCore is an optional world-tracking layer for supported devices. They are complementary subsystems, not a guarantee that every phone can do 6DoF camera passthrough in a headset. Camera access, supported camera configurations, screen optics, thermals, and runtime certification must be validated device by device.
