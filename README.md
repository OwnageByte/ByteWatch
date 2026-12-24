<p align="center">
  <img src="docs/icon.svg" width="96" height="96" alt="ByteWatch icon: download and upload arrows on teal">
</p>

<h1 align="center">ByteWatch</h1>

<p align="center">
  Open-source Android app that shows live internet speed in your notifications and tracks data usage per app by day, month and year. No ads, no trackers.
</p>

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1_today.png" width="24%" alt="Today's data usage for each app, in the light theme">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2_notification.png" width="24%" alt="Live speed notification with download, upload and today's usage">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3_month_dark.png" width="24%" alt="A month of data usage, in the dark theme">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4_settings.png" width="24%" alt="Settings, with four color themes">
</p>

## Install

Download the APK from the [latest release](https://github.com/OwnageByte/ByteWatch/releases/latest) and open it on your phone. Android may ask you to allow installs from your browser or file manager first.

## Features

- [x] Live internet speed in the status bar and a silent notification
- [x] Per-app data usage by day, month and year
- [x] Wi-Fi and mobile data shown separately
- [x] Settings with a choice of four color themes

### Live speed

- The status bar icon shows the combined download and upload speed. The notification shows each one separately, for example `↓ 1.2 MB/s   ↑ 340 KB/s`.
- With usage access, the notification also shows today's mobile and Wi-Fi data, for example `Mobile: 461.5 MB   Wi-Fi: 3.07 GB`, refreshed every minute.
- The notification is filled with a muted version of the chosen theme color, light or dark to match the phone. Android keeps colored notifications like this one above the normal ones.
- Speeds are shown in KB/s, MB/s and GB/s.
- The notification makes no sound or vibration and is hidden on the lock screen.
- Speed is checked once a second, and checking pauses while the screen is off to save battery.
- It starts when you open the app, when the phone restarts and when the app updates. **Stop** in the app turns it off until the next of these.
- While the phone has no internet, about half a second after it drops, the notification switches to a quiet **No internet connection** notice. Wi-Fi that's connected but can't reach the internet counts as offline. The speed comes back as soon as the internet does, with any battery setting.
- To hide the notification completely while offline, turn off ByteWatch's **Offline status** notifications. **Settings > Hide while offline** opens that setting. Apps can't create a notification type that starts switched off, so this is a one-time step.
- If Android stops ByteWatch while the phone is offline, live speed restarts by itself when the internet comes back. On Android 12 and newer this needs **Unrestricted** battery usage (**Settings > Battery usage** opens App info; choose **App battery usage**, then **Unrestricted**). Otherwise it comes back when you open ByteWatch.

### Data usage

- Shows how much data each app used in a day, month or year, biggest first, with Wi-Fi and mobile data shown separately.
- Starts at today. Use **Day**, **Month** and **Year** to switch, and the arrows to go back or forward.
- Tap **Total**, **Wi-Fi** or **Mobile** in the totals to order the apps by that amount.
- When a period goes back further than Android's history, the app says from which date data is available.
- The numbers come from the records Android already keeps; ByteWatch stores nothing itself.
- Needs **usage access**. The app explains why and opens the right settings page.
- The operating system, removed apps and hotspot/tethering are each shown as one entry.
- Totals match the phone's Settings. Data that Android counts for the phone but not for any app (for example calls over mobile data and network overhead) is shown as **Other**.

### Settings

- The gear button next to the title opens Settings. Back returns to the main screen.
- **Theme**: **System** (the default) follows the phone's dark mode; **Light** and **Dark** keep ByteWatch one way. Then a color: Teal (the default), Blue, Green or Amber, each with a light and a dark version. The choices are saved on the phone.
- **Live speed**: shows whether notifications are on, whether the notification hides while offline, and whether battery usage is Unrestricted, and opens each setting.
- **Data usage**: shows whether usage access is allowed, and opens that setting.
- **About**: the version, and a link to the source code.

## Privacy

ByteWatch reads everything directly from Android. It has no internet permission of its own, so nothing leaves your phone. It has no accounts, analytics, ads or Google Play Services.

## Permissions

| Permission | Why it's needed |
|---|---|
| `POST_NOTIFICATIONS` | Lets the live speed notification and status bar icon appear. The app asks for it on Android 13 and newer. |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE` | Keeps live speed running while you use other apps. |
| `RECEIVE_BOOT_COMPLETED` | Starts live speed again after the phone restarts. |
| `ACCESS_NETWORK_STATE` | Checks whether the phone is online, to hide the notification while it isn't. |
| `PACKAGE_USAGE_STATS` (usage access) | Reads per-app data usage that Android records. You turn it on in Settings > Usage access. |
| `QUERY_ALL_PACKAGES` | Shows the name and icon of every app that used data, including apps without a launcher icon. |

## Requirements

Android 8.0 (API 26) or newer.

## Known limitations

- On Android 8 and 9, mobile data usage may not be shown yet. Android 10 and newer are fully supported.
- How far back usage history goes depends on the phone, because Android decides how long to keep it.

## Building

1. Clone the repository.
2. Open it in the latest stable Android Studio, or build from the command line:

   ```
   ./gradlew assembleDebug
   ```

3. Run the unit tests with `./gradlew testDebugUnitTest`.

Debug builds have their own app ID, `io.github.ownagebyte.bytewatch.debug`, and show as **ByteWatch Debug**, so they can be installed next to a release build.

## Contributing

Issues and pull requests are welcome. Put all user-visible text in `app/src/main/res/values/strings.xml` so the app can be translated.

## License

[GNU General Public License v3.0](LICENSE)
