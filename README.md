# Aurophile

Aurophile is an Android app, designed for the Pixel 11 Pro, that tracks your chance of seeing the aurora in Fairbanks, Alaska, and alerts you ahead of good nights during your trip.

## Download

Get the latest APK from the [Releases page](../../releases/latest). On your Android phone, open the APK and allow installs from your browser or Files app when asked. Requires Android 12 or newer.

## What it does

- **Tonight:** a viewing chance (%) that combines aurora activity, cloud cover, darkness and moonlight. It also shows the best viewing window, a live "right now" reading, and an hour-by-hour chart.
- **3 Nights:** tonight, tomorrow and the night after, each with an hourly breakdown. The app stops at 3 nights because NOAA's official Kp forecast only covers 3 days.
- **Alerts** (trip nights only, any night at 30% or higher):
  - **3 days ahead:** as soon as a trip night appears in NOAA's 3-day forecast. This includes nights just before your trip starts.
  - **Day before:** after noon Alaska time.
  - **Evening of:** about 2 hours before dark.
  - **Happening now:** checks every 15 minutes while it's dark. At 70% or higher, it rings like an alarm and opens full screen, even through Do Not Disturb if you allow it.
- **Spots:** darker viewing spots near Fairbanks with one-tap directions.
- **Photo:** camera settings for tonight, plus tips for your Pixel 11 Pro.
- **Red night-vision mode:** red-on-black display with a dimmed screen. Tap the eye icon in the top bar.
- **Home-screen widget:** tonight's chance and best window.

All times are shown in Alaska time (AKST/AKDT).

## Build and install (Android Studio)

1. Open **Android Studio** → **Open** → choose this project folder. Let Gradle sync finish. The first sync downloads dependencies and takes a few minutes.
2. On your Pixel: **Settings → About phone →** tap **Build number** 7 times. Then go to **Settings → System → Developer options** and turn on **USB debugging**.
3. Plug the phone in and allow the debugging prompt on the phone.
4. Pick your Pixel in the device menu and press **Run ▶**.

Or from Terminal in the project folder (macOS, with Android Studio installed), which builds the optimized release version and installs it on a plugged-in phone:

```
bash build.sh
```

## First launch checklist

1. Allow notifications when asked.
2. Go to **Settings** (the last tab) → **Set trip dates**. Pick your first and last night in Fairbanks.
3. Under **Permissions for reliable alerts**, tap **Allow** on each item:
   - Full-screen alerts
   - Ring through Do Not Disturb
   - Unrestricted battery (keeps the overnight checks running)
4. Use **Test your alerts** to hear the strong-aurora alarm.
5. Long-press your home screen → **Widgets** → **Aurophile** to add the widget.

## Battery and data

- **No background service:** nothing runs constantly, and there's no GPS. Android's job scheduler runs short checks and groups them with other apps' work.
- **Forecast check:** every 6 hours. From 3 days before your trip until it ends, it runs hourly.
- **Live "happening now" checks:** every 15 minutes, but only scheduled from the day before your trip until the day after. They exit immediately unless it's dark on a trip night.
  - Kp is re-downloaded every 3 hours and clouds every hour.
  - NOAA's large live aurora file is skipped when clouds are 80% or more, because an alert can't fire then.
- **Animated sky:** can be turned off in Settings → Display. It's always still in night-vision mode.
- **Release build:** shrunk and optimized with R8.

## How the chance is calculated

For each hour: `activity × time-of-night × clear-sky × darkness × moonlight`

- **Activity:** from NOAA's Kp forecast. Fairbanks sits under the auroral oval, so even Kp 2 is often visible overhead. The live reading uses NOAA's OVATION model.
- **Clear sky:** from Open-Meteo's cloud forecast. Thin high cloud counts for half.
- **Darkness:** from the sun's position, calculated on the phone.
- **Moonlight:** a bright moon that is up lowers the chance, but less so during strong aurora.
- **Time of night:** activity tends to peak around 12:30 AM in Fairbanks.

The night's chance is its best 2-hour stretch. The weights are in `domain/ViewingModel.kt` if you want to adjust them.

## Google Play build

`bash play.sh` builds the Play Store bundle (`Aurophile-1.1.aab`) and walks you through capturing store screenshots. It needs the upload key in `signing/`, which is kept on the build machine only and never committed.

## Privacy

Aurophile has no account, ads or tracking. See [PRIVACY.md](PRIVACY.md).

## Data sources

- NOAA Space Weather Prediction Center: planetary Kp forecast and the OVATION aurora model (free, no key)
- Open-Meteo: hourly cloud cover and temperature (free for non-commercial use, data licensed under CC BY 4.0)
