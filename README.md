# Video FW

Independent Android video-player starter project.

## First-version behavior
- Import multiple video files in one selection.
- Use the single Play button to start playback; it changes to Pause while playing.
- Imported videos are queued and played sequentially.
- All other visible controls are inactive placeholders.

## Format compatibility
The picker accepts files exposed by Android as `video/*`. Playback is provided by AndroidX Media3 ExoPlayer and depends on the codecs/decoders available on the device. Common MP4, WebM, and supported 3GPP/Matroska variants may work; no app can guarantee every codec or damaged/unsupported file on every Android device.

## Build
Open the project in Android Studio and build the `app` module.
