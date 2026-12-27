# At a Glance Widget — v1.0.0

A Pixel-style Android home-screen widget in Kotlin. It shows the day, date, current time, minimal weather, and today's calendar events. It resizes from 2×1 to 5×2, and its text and icons grow or shrink with the widget size. It includes an in-app settings screen for background, transparency, font, and the At a Glance feature list.

All features now use live data sources. Each connected feature asks for your permission the first time you connect it. Fitness can connect with Google Health Connect, Samsung Health, or Strava; the others connect through the supporting Android permission or app.

## Deliverables

| Item | Path |
| --- | --- |
| Installable debug APK (21 MB, Android Debug signature; also on the [download page](https://at-a-glance-widget-apk-57y1hf-preview.freebuff.site/)) | [`at-a-glance-widget-v1.0.0-debug.apk`](at-a-glance-widget-v1.0.0-debug.apk) |
| Interactive browser design preview | [`design-preview/index.html`](design-preview/index.html) |
| Preview screenshots | [`preview/design-desktop.png`](preview/design-desktop.png), [`preview/design-2x1-rounded.png`](preview/design-2x1-rounded.png), [`preview/design-5x2-space-grotesk.png`](preview/design-5x2-space-grotesk.png) |
| Android source | [`app/`](app/) |
| Font and icon licenses | [`licenses/`](licenses/) |

APK SHA-256: `124291d8728249cf7894b27ac5304a26d75ed43648f6528752625820f1cc8669`

## Install and use

1. Download [`at-a-glance-widget-v1.0.0-debug.apk`](at-a-glance-widget-v1.0.0-debug.apk) from this repo, or from the [download page](https://at-a-glance-widget-apk-57y1hf-preview.freebuff.site/), or build it with `./gradlew assembleDebug`. Copy it to an Android 8.0+ phone. You can also run `adb install -r at-a-glance-widget-v1.0.0-debug.apk`.
2. Open **At a Glance**.
3. Tap **Add to home screen** and approve the launcher prompt. If the launcher does not support pinning, touch and hold the home screen → **Widgets** → **At a Glance**.
4. Touch and hold the widget and drag its handles to resize it.
5. Return to the app to change background, font, features, calendar options, weather location, bedtime, and commute buffer.
6. Tap any calendar row on the widget to open your calendar app. Tap anywhere else to open settings.

The app asks for calendar access when you tap **Allow**, and for coarse location only when you tap **Use my location**. For each feature under **Device & wellbeing** and **Your day**, tap **Connect** to see a short permission note and then the Android or app permission screen. Weather needs network access and loads automatically after the widget is added.

## Refined scope for this build

### Widget behaviour

- **Mode**: **Full** (default) shows the date, time, weather, calendar events, and context row. **Minimal** shows only the short date and weather, like a reference photo: date on line one, weather icon and temperature on line two. The clock, event row, and context row are hidden in Minimal mode. Choose the mode in **Appearance → Mode**. The choice applies to the live preview and the home-screen widget.
- **Day, date, time**: locale-aware date and 12-hour time, for example `Tuesday, October 14` and `9:30 AM`. A minute alarm updates the widget at each minute boundary while the device is awake.
- **Minimal weather**: condition icon and temperature (for example `72°`). It uses the last cached value and shows `—°` until the first fetch completes.
- **Calendar events**: all of today's events, from `CalendarContract.Instances`, including recurring instances. All-day events show first, then timed events in start-time order. At local 00:00 the previous day's schedule is dropped and the new day's schedule is shown. All-day events follow local calendar dates, so they end at local midnight. A timed event that spans midnight stays while it is still running. A 2-row widget shows every event on its own row, with the label first and then the title: `All day  Event title` or `2:00 – 3:00 PM  Event title`. No event is hidden behind a `+N more` count. When the rows are too tall for the widget, the event rows shrink together so all events stay listed. A 1-row widget shows the events inline beside the current time with the same label-first order, for example `11:35 AM • All day Kuang • 2:00 PM Design review`. A bullet (`•`) separates the time from the first event and each event from the next. The inline text keeps its normal size and is cut with an ellipsis at the right edge. When there are no events, the widget shows `No events today`.
- **Calendar options**: **Show all-day events** (on by default) hides or shows all-day events in the widget. **When timed events show** has four choices: **Static** (default, shows today's timed events all day), **1 hr before**, **30 mins before**, and **15 mins before** (a timed event appears only once it starts within that time). A running event stays visible. Choose both in **Calendar & weather → Upcoming**.
- **Adaptive sizes**: declared resize range is 2×1 up to 5×2. The layout has three width classes (narrow, medium, wide) and two height modes (1-row compact, 2-row). A 1-row height is compact: the widget is compact when its height is under 100 dp, or too short for the date line, time line, and one full-size event row. Then the events flow beside the time on the same line, separated by a bullet (`•`). In the compact layout the events never shrink, and the fitness and context rows are hidden.
- **Dynamic type**: all text sizes, padding, and icon sizes scale continuously with the widget's reported width and height. The scale is `0.85 × (width / 300) + 0.15 × (height / 156)`, clamped to 0.68–1.25. A 4×2 widget is the 1.0 reference (20sp date, 16sp temperature, 14sp event title). A 2×1 widget uses the 0.68 floor (13.6sp date), and a 5×2 widget uses the 1.25 cap (25sp date, 20sp temperature). Small secondary text has its own floor so it stays readable. Resize events redraw the widget with the new sizes.
- **Background**: **None** (fully transparent) or **Rounded** with a 0–100% opacity slider and five dark tints: Charcoal, Slate, Espresso, Pine, Plum. Text stays white with a light shadow for legibility on wallpapers.
- **Fonts**: Google Sans Flex (shown as Google Sans), Space Grotesk, Inter, Roboto, and Segoe UI. The widget draws its rows with the chosen font as bitmaps in the app process, so the selected font also shows on the home screen.
- **Text size**: a 80–140% slider in **Appearance → Font** changes text and icon size in the live preview while dragging and on the home-screen widget when released. It multiplies the size that comes from the widget's width and height, so the widget still grows and shrinks when resized. Padding stays tied to the widget size.
- **Widget padding**: a 0–24 dp slider in **Appearance → Font** sets the left and right space inside the widget. It updates the live preview while dragging and the home-screen widget when released. The value scales with the widget size. Lower values let content use more of the screen width; 0 dp removes the side inset so content reaches both edges. Default is 14 dp.

### Feature status

| Feature | Status | What it does now |
| --- | --- | --- |
| Timer & stopwatch | Live (connect) | Reads running timers and stopwatches from Clock app notifications. Connect opens notification access. |
| Bedtime | Live | Evening reminder using the bedtime set in the app (default 10:30 PM). Shows after 5 PM until bedtime on 2-row widgets. |
| Fitness | Live (connect) | Today's step count from Health Connect. Choose Google Health Connect, Samsung Health, or Strava, then allow Health Connect step access. |
| Connected devices | Live (connect) | Brief alert when a Bluetooth audio device (A2DP or headset) connects. The alert hides itself after about two minutes. Connect asks for the Nearby devices permission. |
| Flashlight | Live (connect) | Shows a row when the system flashlight setting is on. Connect asks in the app first. |
| Location history | Live | Lets **Use my location** use the freshest cached device fix for weather. It is switched on when device location succeeds. No location history is stored. |
| Home and work | Live (connect) | Drive time from your current location to work (before noon) or home (from noon). Connect asks for location; enter both addresses in the panel. |
| Sensitive content on lock screen | Live | On shows event titles. Off replaces titles with `Busy` on the widget. See the lock-screen limitation below. |
| Upcoming (calendar) | Live | Today's events in the widget, all-day first, then timed; asks for `READ_CALENDAR`. Settings for all-day events and the timed-event lead time. |
| Commute | Live (connect) | Drive time from your current location to home or work, using the same route and addresses as Home and work. The commute buffer is used by Time to leave. |
| Time to leave | Live | Shows `Leave by …` or `Leave now` for the next non-all-day event within 12 hours, using the commute buffer. |
| Weather | Live | Open-Meteo current temperature, condition icon, and `°F`/`°C` unit. |
| Alerts | Live (US only) | Highest-severity active alert from the National Weather Service for US coordinates. No alert outside the US. |

### Context row rules

On 2-row widgets, one context row shows live items. A severe weather alert, a running timer or stopwatch, or the flashlight (when it is on) wins alone. Other live items take turns every five minutes: connected audio device, leave-by estimate, home/work route time, commute time, and bedtime reminder. Items with no data yet (not connected, no alarm, or no saved addresses) are skipped. The step count has its own row under the event list and shows `Connect fitness in settings` until a step source is connected; after local midnight it shows `Updating steps…` until the new day's steps are read. In the app preview and the browser preview, the context row rotates every 3 seconds through the enabled sample items.

### Feature connections

- **Timer & stopwatch:** turn on notification access for At a Glance in system settings. The listener reads only Clock app notifications (packages with `clock`, `deskclock`, or `alarm` in the package name, such as Google Clock and Samsung Clock). A row appears while a timer or stopwatch notification is active: for example `Timer · 4:32 remaining` or `Stopwatch · 00:12.34`. It clears when the notification goes away.
- **Fitness:** choose the step source and tap **Connect**. A first-time dialog explains what is read, then Android opens the Health Connect permission screen for steps only (`android.permission.health.READ_STEPS`). Health Connect is the shared on-device store: Google Health Connect writes steps there, Samsung Health syncs steps there since version 6.22.5, and Strava does not offer daily steps in its public API, so the Strava choice reads Health Connect and counts steps that a sync app copies there. Steps refresh about every two minutes while the widget is active and every 15 minutes in the background. **Disconnect** takes back the Health Connect permission and clears the cached count.
- **Connected devices:** allow the Nearby devices / Bluetooth permission (`BLUETOOTH_CONNECT` on Android 12+, `BLUETOOTH` before). When a Bluetooth audio device connects, the widget shows a brief alert such as "Pixel Buds connected" and dismisses it after two minutes. It does not repeat while the same device stays connected. Device battery level is not exposed by the public Android API.
- **Flashlight:** the first connect shows an in-app permission note. The widget reads the system `flashlight_enabled` setting. If a phone does not publish that value, no flashlight row appears.
- **Home and work / Commute:** allow location, then save a home address and a work address. Addresses are looked up with Open-Meteo geocoding. Drive time comes from the public OSRM demo route service; there is no live traffic. Before noon the route goes to work, from noon it goes home, and travel time refreshes about every 15 minutes. If OSRM is unreachable, the last saved time stays.

## Design decisions and limits

- **Segoe UI is not redistributable.** The Segoe UI option bundles **Selawik**, Microsoft's open, metric-compatible Segoe UI alternative (MIT). The app labels the note under the font picker.
- **Lock-screen widgets are not available to third-party apps on modern Android.** The “Sensitive content on lock screen” option therefore masks calendar titles on the home-screen widget. The label follows the requested feature list, and the in-app description states this exact behaviour.
- **Feature data limits.** Timer and stopwatch depend on Clock apps posting a notification. Connected devices shows a brief connect alert based on the last refresh (about every two minutes), not device battery level (no public battery API). Flashlight depends on the system `flashlight_enabled` setting. Commute time uses the public OSRM demo server without live traffic and needs location plus saved addresses. Strava has no daily-step API, so the Strava option reads Health Connect.
- **US alerts only.** Open-Meteo does not supply alerts. The National Weather Service endpoint covers US points. Other locations show weather but no alerts.
- **Weather refresh cadence.** Weather refreshes when a widget is added, when relevant settings change, and about every 30 minutes through WorkManager. A 15-minute staleness guard limits repeat requests. If a request fails, the last cached weather remains.
- **Minute updates are best-effort.** The update alarm uses `AlarmManager.setWindow` with `RTC` and a 10-second window, not exact alarms. Deep Doze can delay it; the clock catches up when the device wakes or the widget is redrawn.
- **Widget size is launcher-controlled.** The widget requests 4×2 by default (Android 12+) and allows 2×1 through 5×2. Some launchers apply different cell sizes or clamps. Two-cell widths use a smaller date/weather pair so `Tue, Dec 22` and `72°` still fit around 130 dp.
- **The browser preview is a mock.** `design-preview/index.html` uses HTML/CSS/JS and local copies of the bundled fonts. It is for visual review and interaction checks. It is not Android rendering.
- **Debug APK only.** The APK is signed with the standard Android debug key and is not configured for Play Store release.

## Build from source

Requirements: JDK 17, Android SDK Platform 35, Android Build-Tools 35.0.0, and internet access for the first Gradle sync.

```bash
# Point Gradle at your SDK. local.properties is ignored by git.
printf 'sdk.dir=/path/to/android-sdk\n' > local.properties

./gradlew testDebugUnitTest assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk

./gradlew installDebug          # install on a connected device
```

You can also open the folder in Android Studio (Ladybug or newer) and run the `app` configuration.

- Gradle 8.9, Android Gradle Plugin 8.7.3, Kotlin 2.0.21, Compose BOM 2024.12.01, WorkManager 2.9.1, compile/target SDK 35, min SDK 26.
- `tools/generate_widget_layouts.py` generates `res/layout/widget_at_a_glance.xml`. Run it after editing the layout template. The template has one `ImageView` row for each of up to six event rows and only uses standard framework views and public RemoteViews methods.

## Project structure

```
app/src/main/java/com/ataglance/widget/
├── MainActivity.kt
├── data/
│   ├── AppSettings.kt        feature list, defaults, enums
│   ├── SettingsStore.kt      SharedPreferences persistence
│   ├── WeatherApi.kt         Open-Meteo forecast + geocoding, NWS alerts
│   ├── WeatherCodes.kt       WMO code → icon/condition
│   ├── CalendarRepository.kt CalendarContract.Instances query
│   ├── FitnessRepository.kt  Health Connect step read, cache, day reset
│   ├── ConnectedDevicesRepository.kt  Bluetooth audio device name
│   ├── CommuteRepository.kt  OSRM route time + texts
│   ├── FlashlightRepository.kt  system flashlight setting
│   ├── TimerText.kt          Clock notification text parser
│   ├── WidgetTextFormat.kt   date/time/event/bedtime/leave-by formatting
│   └── LocationHelper.kt     freshest cached coarse location
├── ui/
│   ├── SettingsViewModel.kt
│   ├── AtAGlanceSettingsScreen.kt   Compose settings + feature list
│   ├── WidgetPreview.kt             Compose live preview and wallpaper stage
│   └── theme/Theme.kt
└── widget/
    ├── AtAGlanceWidgetProvider.kt   AppWidgetProvider + minute/time-change receiver
    ├── WidgetRenderer.kt            RemoteViews, fonts, background bitmap, rows
    ├── WidgetLayoutSpec.kt          size bucket → typography/padding
    ├── WidgetUpdateScheduler.kt     minute window alarm + WorkManager
    ├── WeatherRefreshWorker.kt
    ├── FitnessRefreshWorker.kt
    ├── ExtrasRefreshWorker.kt      devices + commute
    ├── ClockNotificationListener.kt  timer/stopwatch + notification access check
    └── FontCatalog.kt
```

Other important paths:

- `app/src/main/res/layout/widget_at_a_glance.xml` — generated widget layout with bitmap row views, including one `event_block` view for all event rows.
- `app/src/main/res/xml/at_a_glance_widget_info.xml` — resize range, default 4×2 target, preview image.
- `app/src/main/res/drawable/ic_weather_*.xml` — hand-built minimal weather vectors.
- `app/src/main/res/drawable-nodpi/widget_preview.png` — widget picker image.
- `app/src/test/java/com/ataglance/widget/WidgetLogicTest.kt` — JVM unit tests (see Verification below).

## How it works

- **Widget mode setting:** `widgetMode` is saved in SharedPreferences as `widget_mode` (`full` or `minimal`). `WidgetLayouts.forSize` uses the short date in Minimal mode. `WidgetRenderer` draws only the date row and the weather row in Minimal mode and hides the other rows. The Compose preview does the same.
- **Text size setting:** `fontSizePercent` is saved in SharedPreferences and passed to `WidgetLayouts.forSize`. The same value drives the Compose preview (with a live drag override) and the widget row bitmaps.
- **Widget padding setting:** `widgetPaddingDp` is saved in SharedPreferences and passed to `WidgetLayouts.forSize`, which multiplies it by the widget size scale and uses it as the left and right padding. The Compose preview uses the same value with a live drag override, and `WidgetRenderer` sets the same padding on the home-screen widget.
- **Widget UI:** standard `RemoteViews` and public framework views only. Android ignores app font resources in launcher-inflated widget layouts, so `WidgetRenderer` draws each row (text with the chosen Typeface, plus icons) into a bitmap and sends it with `setImageViewBitmap`. The optional backdrop is drawn the same way. Text sizes, ellipsis, padding, and icon sizes come from the same size spec as the in-app preview.
- **Updates:** `onUpdate` schedules the next minute tick and a weather refresh, then renders all widget IDs. `onAppWidgetOptionsChanged` re-renders for the new size. Minute ticks update all widgets and reschedule. WorkManager refreshes weather and alerts, then redraws. Settings changes redraw immediately.
- **Calendar:** queries `CalendarContract.Instances` from one day before now to 14 days ahead. `CalendarRepository.pickEvents` drops events that ended at or before `now`, keeps today's all-day events (when the setting is on) and today's timed events (plus a running event that began yesterday), applies the lead-time filter to upcoming timed events, and returns all-day events first, then timed events by start time. At local 00:00 the previous day's events have ended, so the widget switches to the new day's schedule. All-day events are stored by Android as UTC midnights; `localizeAllDay` moves their start and end to local midnight for the same dates, so an all-day event ends at local midnight. The query runs only after `READ_CALENDAR` is granted.
- **Calendar settings:** `calendar_show_all_day` (boolean, default `true`), `calendar_show_all_events` (boolean, default `true`), and `calendar_event_lead_time` (`static`, `1h`, `30m`, or `15m`; default `static`) are saved in SharedPreferences. `WidgetRenderer` passes them to `CalendarRepository.readState`, so timed events follow the lead-time choice, all-day events follow the all-day switch, and the event list follows the Show all events switch (off = only the first event stays). The in-app preview uses sample events placed a few minutes to a few hours from now, so all three choices are visible.
- **Many events on a 2-row widget:** `WidgetRenderer` lists every event that the calendar settings return. It draws all event rows into one bitmap for the `event_block` ImageView. One calendar icon sits at the start of the first row, and every row shares the same indent: the time label (`All day` or a clock range), then the event title. It measures the primary, time, context, and event rows against the widget height. When the event rows do not fit at full size, only the text shrinks (down to 40%) so all events stay visible; no `+N more` row is added. The Compose preview and the browser mock use the same rule with an estimated row height.
- **Dynamic type and fixed notification indent:** text and weather icons scale with the widget size and the text size setting. Notification rows (events, fitness, live context) keep a fixed 15 dp icon and 6 dp gap, so the text indent (21 dp) stays the same when the widget is resized, when the text size changes, or when event text shrinks to fit.
- **Weather:** Open-Meteo forecast API and geocoding API, no API key. NWS `alerts/active` for US points. Both use HTTPS with timeouts and `HttpURLConnection`; JSON is parsed with `org.json`.

## Verification done

- `./gradlew testDebugUnitTest assembleDebug` completed successfully.
- Unit tests: **21 passed, 0 failed, 0 errors**. They cover size bucket selection, short heights that switch events inline beside the time, bullet-separated inline events, dynamic type scaling from 2×1 to 5×2, manual text size scaling and clamping, widget padding values and clamping, Minimal mode date pattern and fallback, date/time formatting, weather-code mapping, event time/inline text, all-day and ongoing events, cross-noon and tomorrow formatting, midnight rollover to the next day's schedule, all-day events ending at local midnight, all of today's events with all-day first and timed in start order, the show-all-day switch, the show-all-events switch, the four lead-time choices, leave-by rules, bedtime rules, relative timestamps, fitness step text and day rollover, timer and commute text, and the brief connected-device alert window.
- APK SHA-256: `124291d8728249cf7894b27ac5304a26d75ed43648f6528752625820f1cc8669` (21,617,696 bytes).
- **Not verified for the new connections:** Health Connect permission and step read, notification access timer read, Bluetooth device name, flashlight setting, OSRM route fetch, and all first-time permission dialogs were not run on a phone or emulator in this environment. The app compiles and the pure formatting logic is unit-tested.
- APK metadata checked with `aapt2 dump badging`: package `com.ataglance.widget`, version `1.0.0` (1), min SDK 26, target/compile SDK 35, launcher activity present.
- Dynamic type scale, padding, icon sizes, the multi-event order, the show-all-day switch, and the lead-time filter were checked by the unit tests only. On-device resize behaviour, the multi-row widget rendering, and home-screen font rendering were not run in this environment.
- APK signature checked with `apksigner verify`: valid Android Debug certificate.
- Browser preview opened in the cloud browser, fonts confirmed loaded, context row and size/background/font controls exercised, and screenshots saved under `preview/`.
- **Not verified:** the APK was not installed or run on an Android device or emulator in this environment. Actual launcher resizing, calendar-provider reads, WorkManager/weather fetches on-device, and the Compose settings screen were not exercised at runtime. Install the APK and check those next.

## Next steps

1. Test the new connections on a real phone: notification access, Health Connect step permission, Bluetooth permission, and location plus home/work addresses.
2. Add a proper release signing config and a release build.
3. Test on Pixel Launcher, Samsung One UI, and Lawnchair; tune the size buckets against the heights those launchers report.
4. Add widgets for other languages and 12/24-hour system preference.

## Data, fonts, and licenses

- Weather: [Open-Meteo](https://open-meteo.com/) (data under CC BY 4.0; check Open-Meteo terms before commercial use). Attribution appears in the app.
- US alerts: [weather.gov](https://www.weather.gov/) / api.weather.gov (US Government open data).
- Route time: [OSRM](https://project-osrm.org/) public demo server (OpenStreetMap data, ODbL). Check OSRM terms before heavy use.
- Steps: [Health Connect](https://developer.android.com/health-and-fitness/guides/health-connect) on the device; nothing is sent off the phone.
- Google Sans Flex, Space Grotesk, Inter, Roboto: SIL Open Font License 1.1. License texts are in `licenses/fonts/`.
- Selawik (Segoe UI alternative): MIT License. Text in `licenses/fonts/`.
- Widget context and feature icons: Material Design Icons / Pictogrammers, Apache 2.0. Text in `licenses/MaterialDesignIcons-LICENSE.txt`; the 12 icon vectors were generated from the `@iconify-json/mdi` package data.
