# Scan Bench: DataWedge vs ML Kit

A small Android app that times two barcode-scanning paths on the same
device:

- **DataWedge intent output** (Zebra devices): the time from a tap on
  "Soft trigger scan" to the moment the scan intent reaches the app.
- **ML Kit Barcode Scanning** (bundled model `com.google.mlkit:barcode-scanning:17.3.0`):
  - a decode benchmark on a synthetic 4032x3024 frame (first scan, plus
    the median of 10 more), and
  - a live CameraX scan (tap to first decode).

There are two build flavors. `broken` uses a typical first-attempt
integration. `fixed` applies the documented fixes. Everything that
differs lives in one file per flavor: `app/src/<flavor>/.../Variant.kt`.

## What breaks

| | broken | fixed |
|---|---|---|
| Scan receiver flag | `RECEIVER_NOT_EXPORTED` | `RECEIVER_EXPORTED` |
| ML Kit formats | `FORMAT_ALL_FORMATS` | `FORMAT_CODE_128`, `FORMAT_EAN_13` |
| Benchmark input | full 4032x3024 frame | downscaled to 1280x960 |
| Scanner client | new client per scan | one client, reused |
| CameraX analysis | `HIGHEST_AVAILABLE_STRATEGY`, `STRATEGY_BLOCK_PRODUCER` | 1280x720 target, `STRATEGY_KEEP_ONLY_LATEST` |

1. **Scans silently never arrive.** DataWedge delivers scans as a
   broadcast from a separate app. A receiver registered at runtime with
   `RECEIVER_NOT_EXPORTED` only takes broadcasts from your own app (see
   [Broadcasts overview](https://developer.android.com/develop/background-work/background-tasks/broadcasts)),
   so DataWedge's intent is dropped. There is no crash. The app just
   never gets the scan. Since Android 14, apps that target it must pass
   one of the two flags for runtime receivers
   ([Android 14 behavior changes](https://developer.android.com/about/versions/14/behavior-changes-14)).
   That makes it easy to pick "not exported" because it sounds safer.
2. **ML Kit looks slower than it is.** The
   [ML Kit barcode guide](https://developers.google.com/ml-kit/vision/barcode-scanning/android)
   says that limiting the scanner to the formats you expect improves
   speed. It also says not to feed native camera resolution: request
   about 2 MP or less, such as 1280x720, and keep CameraX's default
   `STRATEGY_KEEP_ONLY_LATEST`. A benchmark that skips this advice
   measures a configuration mistake, not ML Kit.

## Run it

```
./gradlew assembleBrokenDebug assembleFixedDebug
adb install -r app/build/outputs/apk/broken/debug/app-broken-debug.apk
adb install -r app/build/outputs/apk/fixed/debug/app-fixed-debug.apk
```

Both flavors install side by side: `dev.shipit.datawedgevsmlkit.broken`
and `dev.shipit.datawedgevsmlkit.fixed`.

### Reproduce the receiver break (emulator or any phone)

1. Open **DataWedge intent** and tap **Listen for scan**.
2. Send the intent that the DataWedge profile is set up to emit:

   ```
   adb shell am broadcast -a dev.shipit.datawedgevsmlkit.SCAN \
     -p dev.shipit.datawedgevsmlkit.broken \
     --es com.symbol.datawedge.data_string SHIPIT-0042 \
     --es com.symbol.datawedge.label_type LABEL-TYPE-CODE128
   ```

3. Broken build: the timer runs to **Timed out**. Fixed build (use
   `-p dev.shipit.datawedgevsmlkit.fixed`): **Scan intent received**
   shows `SHIPIT-0042`.

This is a simulated intent sent from adb, not a scan. Do not run adb as
root, which may bypass the export check.

### ML Kit decode benchmark

Open **Decode benchmark** and tap **Run ML Kit benchmark**. The screen
shows the first scan (which includes setup), the median of the next 10,
and whether both barcodes decoded. All numbers come from the run on the
device you are holding. The app contains no hard-coded results.

### On a Zebra device (the real comparison)

1. Install the app and open **DataWedge intent**. The screen should
   read "DataWedge: installed".
2. Tap **Set up DataWedge profile**. This sends `SET_CONFIG` with
   `CREATE_IF_NOT_EXIST` and creates the profile
   `ShipItScanBench-<flavor>`. The profile turns on barcode input and
   intent output (broadcast, action `dev.shipit.datawedgevsmlkit.SCAN`),
   turns off keystroke output, and is tied to this package.
3. Aim at a barcode and tap **Soft trigger scan**. The app sends
   `SOFT_SCAN_TRIGGER` = `START_SCANNING` and stops the timer when the
   intent arrives.
4. For ML Kit on the same device, open **Camera scan** and tap
   **Start camera scan** while aiming at the same barcode.

Use only a device you own or borrowed personally.

## Sources

- ML Kit barcode scanning, Android:
  https://developers.google.com/ml-kit/vision/barcode-scanning/android
- CameraX image analysis (backpressure, `ImageProxy.close()`):
  https://developer.android.com/media/camera/camerax/analyze
- CameraX ML Kit Analyzer:
  https://developer.android.com/media/camera/camerax/mlkitanalyzer
- CameraX releases (1.7.0):
  https://developer.android.com/jetpack/androidx/releases/camera
- Broadcast receivers, export flags:
  https://developer.android.com/develop/background-work/background-tasks/broadcasts
- DataWedge Intent Output, Soft Scan Trigger, SET_CONFIG (Zebra docs):
  https://techdocs.zebra.com/datawedge/latest/guide/output/intent/ ,
  https://techdocs.zebra.com/datawedge/latest/guide/api/softscantrigger/ ,
  https://techdocs.zebra.com/datawedge/latest/guide/api/setconfig/

## Open checks

- CHECK: the DataWedge package name `com.symbol.datawedge`, used only to
  show "installed" and to enable the buttons, did not appear in the
  Zebra pages read. Confirm it on the device (`adb shell pm list
  packages | grep datawedge`).
- CHECK: the `scanner_selection` = `auto` key in the BARCODE plugin
  comes from the Zebra parameter table, not from a verbatim example.
- CHECK: the `LABEL-TYPE-CODE128` label string in the adb command is a
  placeholder. Zebra's docs show the `LABEL-TYPE-...` format (for
  example `LABEL-TYPE-EAN128`). Real devices fill this in themselves.
- CHECK: on real Zebra hardware, confirm that a `RECEIVER_NOT_EXPORTED`
  receiver drops the DataWedge broadcast.
- Emulator timings reflect the host CPU. Label them as emulator numbers
  or re-measure on the handheld.
