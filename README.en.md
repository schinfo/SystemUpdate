# Update-Cockpit – Android app

**English** · [Deutsch](README.md)

*Up to version 1.31.0 the app was called “System Update”.*

A small Android app that shows at a glance how up to date your device and its most important components are. One tap takes you straight to the matching update page.

Developed and tuned for the **Samsung Galaxy S24 FE** (portrait) and the **Samsung Galaxy Tab S10 FE** (landscape). It runs on any Android device from Android 8 on (see [Devices and screen adaptation](#devices-and-screen-adaptation)).

**Language:** The app is in German if the system language is German, otherwise in English. You can switch to the other language in the ⋮ menu; all indicators are then rechecked so their texts appear in the new language.

| Galaxy S24 FE (portrait) | Galaxy Tab S10 FE (landscape) |
|---|---|
| <img src="docs/screenshot-s24fe.jpg" width="260" alt="Update-Cockpit on the Galaxy S24 FE"> | <img src="docs/screenshot-tab-s10fe.jpg" width="560" alt="Update-Cockpit on the Galaxy Tab S10 FE"> |

> **Important:** The app does not install system or app updates itself. Only the manufacturer or the app stores may do that. It shows the status, warns with traffic-light indicators and opens the right page. The only thing it can update is itself (see “Self-update”).

---

## Contents

1. [What the app does](#what-the-app-does)
2. [Devices and screen adaptation](#devices-and-screen-adaptation)
3. [Usage](#usage)
4. [Installing Droid-ify](#installing-droid-ify)
5. [How the indicators decide](#how-the-indicators-decide)
6. [Installing and updating](#installing-and-updating)
7. [External services queried](#external-services-queried)
8. [Known limitations](#known-limitations)
9. [Version history](#version-history)

---

## What the app does

| Tile | Shows | Tapping opens | Indicator |
|---|---|---|---|
| **Large indicator at the top** | Age of the Android security patch | Info window “Security updates”: last update with date and age, Samsung cycle, expected next update (“in about X days” or “X days overdue”), remaining support per Samsung's commitment and a “Check for updates” button | green ≤ 60 days, yellow ≤ 120 days, red older |
| **Bottom line of the large indicator** *(if Droid-ify/F-Droid is installed)* | When the package sources were last queried and when they will be queried next at the earliest. If IzzyOnDroid is unreachable or blocked, the line turns yellow and shows the reason and the next try | Explanation of how package sources are queried | yellow on error |
| **System update** | Date of the security patch | Manufacturer's software update | yes: age of the patch (as above) |
| **Play system update** | Version of the Google Play system update | the page in the settings | yes: age, green ≤ 60, yellow ≤ 120 days, red older |
| **Play Store** | – | “Manage apps” with the app updates | – (technically not possible, see below), bar “Open updates” |
| **Play services** | Version of Google Play services | Play Store page of Play services | yes |
| **WebView** | Version of Android System WebView | Play Store page of WebView | yes |
| **Galaxy Store** *(Samsung only)* | Version | the update list in the Galaxy Store directly | yes: number of app updates |
| **Droid-ify / F-Droid** *(if installed)* | Version | the update view directly | yes: number of app updates |
| **Device info** | Manufacturer and model | Window with all device data (can be shared) | – (bar “Show”) |

**Fixed layout:** The tiles are always in the same places (phone: 4 rows × 2, tablet: 2 rows × 4): System update, Play system update, Play Store, Play services, WebView, Galaxy Store, Droid-ify, Device info. If Droid-ify is missing, its tile stays and shows “Not installed” with “Install ›”. One tap downloads it directly. If F-Droid is installed instead of Droid-ify, F-Droid takes this place. If the Galaxy Store is missing (non-Samsung devices), its place stays empty. Device info is therefore always at the bottom right.

Every tile has the same structure: icon, name, version, a short description and a bar at the bottom (indicator or hint). Tapping a colored bar shows details (for System update and Play system update since 1.34.0). Every app tile has an **“App Info”** button at the top right. It opens the app info page in the Android settings (storage, permissions, uninstall updates …).

## Devices and screen adaptation

Goal of the interface: **everything on one page, without scrolling**. The app builds its interface in code and adapts to the screen width.

| | Galaxy S24 FE | Galaxy Tab S10 FE |
|---|---|---|
| Model number (tested) | SM-S721B | SM-X526B |
| Screen | 6.7 inch, 2340 × 1080 pixels, 385 ppi | 10.9 inch, 2304 × 1440 pixels, 249 ppi |
| Orientation | Portrait | Landscape (portrait works too) |
| Layout | Tiles in **2 columns** (4 rows); rotated to landscape compact in 4 columns (see below) | Tiles in **4 columns** (2 rows): top System update, Play system update, Play Store, Device info; bottom Play services, WebView, Galaxy Store, Droid-ify |
| Scaling | 1× (original size) | about **1.4×**: text, icons and spacing matched to the screen height |
| Tested with | Version 1.9, Android 17, dark theme | Version 1.9, Android 17, dark theme |

**How the app decides:**

- **Narrow (below 700 dp width) = phone:** 2 columns, no scaling. On the S24 FE each tile is only about 157 dp high. That's why the description is one line, the icon 36 dp and the padding tight.
- **Wide (700 dp width or more) = tablet:** 4 columns. In addition everything is scaled by `screen height in dp ÷ 640`, at least 1× and at most 1.45× (variable `zoom`). The description may take two lines.
- **The tiles share the free height evenly.** Other devices therefore get a matching layout automatically. If it gets too tight, e.g. with a very large system font or a small phone, the page scrolls instead of cutting something off.
- **Phone in landscape (wide, but less than 480 dp high):** 4 columns like on the tablet, but compact (variable `flat`): name and version on one line, indicator on two lines plus source line, icon and name side by side in the tiles, below them status and “App Info”, no description. Reason: on the S24 FE in landscape the second row of tiles did not fit on the page.
- Light and dark mode follow the system setting (colors in `res/values` and `res/values-night`).

## Usage

- **Everything on one page:** The tiles share the free screen height. On the phone they are in 2 columns, on the tablet (width 700 dp or more) in 4 columns. On the tablet, text, icons and spacing are scaled to the screen height (Tab S10 FE landscape: about 1.4×) so the large tiles are well filled. Only if the tiles would become too small (e.g. with a very large system font) does the page scroll.
- **Tap a tile:** jump to the update page.
- **Tap the indicator on a tile:** detailed status, for the stores with the list of apps that have an update. “Recheck” queries again immediately.
- **⟳ at the top right:** recheck all indicators and look for a new version of Update-Cockpit.
- **⋮ at the top right (menu):** Device information, Share device info, Recheck all indicators, check for a new version of Update-Cockpit, Galaxy Store: set how to open updates, **Receive test versions** (switch), **Help** (opens this guide on GitHub in the browser), Note, **switch language** (German ↔ English), copyright (opens www.schinfo.de).
- The indicators are checked automatically at start, then at most every 15 minutes. After a visit to the Galaxy Store or Droid-ify they are rechecked immediately on return.

## Installing Droid-ify

For updates of open-source apps from F-Droid sources, Update-Cockpit uses the app **Droid-ify** (`com.looker.droidify`).

**What is Droid-ify?** A free app store for open-source apps, similar to the Google Play Store. It gets its apps from F-Droid and other open-source sources. What you get:

- open-source apps whose code anyone can check
- no ads and usually no data collection (tracking)
- no Google account needed
- apps that are not in the Play Store at all
- updates for all these apps in one place

**Why Update-Cockpit needs it:** The Droid-ify tile shows with its indicator whether there are updates for the open-source apps, and one tap opens the Droid-ify update view directly. The app shows exactly this explanation in its prompt.

- **At start** the app checks whether Droid-ify or another F-Droid client (F-Droid, F-Droid Basic) is installed.
- **If it is missing,** the prompt “Droid-ify is required” appears with three options:
  - **Install:** The app downloads the current Droid-ify version and hands it to the Android installer. Android then asks for your approval, the first time also whether Update-Cockpit may install apps.
  - **Later:** You'll be asked again the next time the app starts.
  - **Don't ask again:** The prompt no longer appears.
- After tapping “Install” the tile shows “Installing …” until Android reports the installation as finished. A second tap does not start a second download. As soon as Android reports “installed”, the tile shows the Droid-ify version and the indicator checks for updates immediately.
- Via **menu ⋮ → “Install Droid-ify”** you can do this manually at any time as long as Droid-ify is missing.
- **Source of the file:** first the official F-Droid archive (`f-droid.org/repo/com.looker.droidify_<version>.apk`, the version comes from the F-Droid package API). If that is unreachable, it comes from the GitHub releases of the Droid-ify project (`github.com/Droid-ify/client`).

## How the indicators decide

### How does the app know what is “up to date”?

Only some of the indicators are based on age. Where there is a source with real version numbers, the app compares against it:

| Tile | Compared with | Type |
|---|---|---|
| **Galaxy Store** | Samsung's update API, for each app individually, with model, Android version and country code (CSC). Apps from other vendors: version on the Galaxy Store website | Version comparison, for Samsung apps matching the device |
| **Droid-ify / F-Droid** | Package lists from f-droid.org and IzzyOnDroid | Version comparison |
| **WebView** | Google's Chrome version list with the share of devices that already get a version | Version comparison, but not device-specific |
| **Play services** | Google's release notes (“Google System Release Notes”) with version and date | Version comparison plus waiting period, not device-specific |
| **System update, large indicator** | Age of the security patch, measured against Samsung's update cycle for the device. In addition Samsung's firmware server for model and region, plus the same model in other regions (Korea and a few countries) | Indicator color: estimate by age. Hint about new firmware: version comparison, for other regions patch month |
| **Play system update** | only the date of the installed version | pure estimate by age |

**Play services in detail:** Google offers no public API that tells a third-party app whether there is something newer for exactly this device. The app does not claim that either. This is how it works:

- Only the first two parts are compared, for 26.49.65 that's **26.49**. Variants depending on device, processor and Android version therefore don't matter.
- **“Up to date”:** The installed version is at least the newest one in Google's release notes.
- **“Rollout started” (system update):** Samsung's firmware server lists firmware with a newer patch month for your model in another region (e.g. Korea, where Samsung usually starts), but not yet for your region. The update should follow soon. The indicator color does not change. Tapping the bar or the large indicator says “not yet in your region” and shows the firmware under “Other region”.
- **“New version on the way” (green):** Google has released a newer version but rolls it out in stages. Only the Play Store shows whether your device already has it.
- **“Update available” (red):** Even a version that Google released at least 35 days ago is missing. The 35 days are based on experience, not on a statement by Google.

**Galaxy Store in detail:** Samsung also rolls out some updates in stages, and the normal query then still returns the old version. That's why the app additionally asks at most once a day with random device IDs. Matches appear under “Currently rolling out” when you tap the indicator; the color does not change. If everything else is up to date, the bar shows e.g. “2 updates on the way” instead of “All up to date”. The API is not officially documented by Samsung. Very fresh rollouts may slip through, and Samsung does not allow some apps to be queried this way.

### The indicators in detail

**Large indicator at the top (Android security update):** On Samsung devices the indicator follows the device's official update cycle. The app reads it from Samsung's own list at [security.samsungmobile.com](https://security.samsungmobile.com/workScope.smsb), where all devices are sorted by monthly, quarterly and semi-annual security updates:

| Cycle per Samsung | green up to | yellow up to | after that |
|---|---|---|---|
| monthly (e.g. Galaxy S24 FE) | 45 days | 75 days | red |
| quarterly (e.g. Galaxy Tab S10 FE) | 105 days | 135 days | red |
| semi-annual | 200 days | 240 days | red |
| unknown / not a Samsung device | 60 days | 120 days | red |

- **Device no longer in Samsung's lists:** If the marketing name (confirmed via Google's official device list) is in none of Samsung's update lists, the indicator immediately shows “No more regular updates – Samsung no longer lists your device in its update lists” and the date of the last security update. Yellow as long as this update is at most 120 days old, red after that.
- **Tapping the large indicator** opens the “Security updates” window. The expected next update is an estimate: date of the last patch plus Samsung's cycle (monthly 30, quarterly 91, semi-annual 182 days). If the date has passed, it says “X days overdue”. Samsung does not announce fixed dates, and updates often arrive one to three weeks after the first of the month. With an unknown cycle nothing is estimated.
- **Installation date:** Android only reports the patch level (e.g. 5 November), not the day the update was installed (e.g. 25 November). That's why the app checks the patch level after every restart and every time it opens. If it has changed, the app remembers that day as the installation date. For the currently installed patch level you can enter or change the date yourself in the “Security updates” window with the **“Installation date”** button. The date is stored only on the device, so phone and tablet each have their own. “Next update” and “overdue” are calculated from the installation date, without a date from the patch level.
- **The third line** shows the cycle, the One UI version and the Android version, e.g. “Samsung updates monthly · One UI 9.0 · Android 17”. Device info has more (marketing name, One UI, update cycle with source and date).
- **Official sources only:** Samsung lists devices only by marketing name (“Galaxy S24 FE”), not by model number (“SM-S721B”). The app takes the marketing name from the device name in the settings, also in short form: “S24 FE” becomes “Galaxy S24 FE”. If the name was renamed to something completely different, it looks it up once in Google's official device list (`storage.googleapis.com/play_public/supported_devices.csv`). Data from third-party sites is deliberately not used.
- **Remaining support** (since 1.31.0): The “Security updates” window also shows how many major updates (Android and One UI) are still coming and up to which Android version, until when there will be security updates (with remaining time), until when monthly and from when quarterly, and from when only security updates come. Samsung does not offer this for reading out, so the commitments are stored in the app: from Samsung's overview for the Enterprise Edition (as of 10/2026) and for the Galaxy A16 from Samsung's press release (6 major updates, 6 years of security updates). The year of the last major version is estimated (one per year). Models not listed there show “No Samsung support commitment is stored for this model”.
- If the matching fails, device info shows a note with the reason under “Samsung update cycle” (e.g. which names were searched and which lists were found).
- Samsung's list is loaded at most once a week. ⟳ at the top right reloads it immediately.

**Galaxy Store and Droid-ify / F-Droid:** green = all apps up to date, yellow = 1–2 updates, red = 3 or more, grey = check not possible (e.g. no internet).

- *Galaxy Store:* Checked are (1) all apps installed via the Galaxy Store or for which Android has registered it as the update owner (Android 14 and later), (2) all preinstalled Samsung apps (`com.samsung.*`, `com.sec.*`, `com.osp.*` = Samsung account) and (3) all preinstalled apps with a launcher icon, including partner apps like Microsoft, Netflix or Facebook that Samsung updates via the Galaxy Store. Each app is queried individually at Samsung's update API, with device model, Android version, mobile country code (MCC/MNC) and Samsung country code (CSC, e.g. “DBT” for Germany), just like Samsung's own apps do. This API does not know apps from other vendors (“not approved as stub”). For them the app queries the version on the Galaxy Store website (`galaxystore.samsung.com/api/detail/<package name>`) and compares the version names. Found versions are cached for 1 hour, “not in store” for 3 days. Modules installed by Good Lock are checked too. They carry the suffix “in Good Lock” because their updates are only available there. If there are only such updates, the indicator shows e.g. “2 in Good Lock”. Apps from the Play Store are deliberately not checked here, even if the Galaxy Store shows an update for them (example: Wikipedia), because the store the app came from should update it. An update is a `resultCode 2` response or a higher version number than the installed one. This is not an officially documented Samsung API. When you tap the indicator, it also shows how many apps were checked, how many responses came back and which country code was used.
- *Disabled and removed apps don't count:* Apps that were disabled in the settings or removed for the user with tools like **Canta** or via ADB (`pm uninstall --user 0`) are not checked. No updates are reported for them, even if the store had some.
- *Gentle querying of package sources:* IzzyOnDroid once temporarily blocked the app for too many individual requests. Since then the app loads the complete package list from IzzyOnDroid only once (`apt.izzysoft.de/fdroid/repo/index-v1.json`, the same file Droid-ify reads) and keeps a compact copy for **2 hours**. After that it asks with an ETag whether anything has changed. If not, nothing is downloaded again. For f-droid.org the responses are cached per app for up to **4 hours**. Before each check, however, the app reads the small file `entry.json` there: if a new package list has been published, it fetches all responses again right away. During the first hour after a new list, responses are only kept for 15 minutes in case the API lags behind. If IzzyOnDroid refuses or blocks, the app does not ask there again for 2 hours and loads the list from a mirror server. If that is unreachable too, the app keeps using the saved copy for up to **7 days**. At most 3 requests run at the same time; on “too many requests” (HTTP 429), server errors or timeouts it retries up to twice.
- *Honest display on server problems:* If an app still remains unchecked, the indicator shows grey “Not all checkable” instead of “All up to date”. The window then lists the affected apps.
- *Hide list (Galaxy Store only):* When you tap the Galaxy Store indicator, there is a **“Hide …”** button next to “Recheck”. There you tick apps whose updates should not be reported, e.g. leftovers of apps removed with Canta that Android still considers installed. Hidden apps don't count for the indicator. In the window they are listed under “Hidden”. Unticking reports them again. The list is saved. Droid-ify / F-Droid has no such button.
- *Droid-ify / F-Droid:* Checked are all user-installed apps that don't come from the Play Store, the Galaxy Store or another manufacturer store. Android does not always register Droid-ify as the installation source, e.g. when installing via Shizuku or root or when an app was installed earlier with F-Droid or directly from GitHub. Droid-ify still shows updates for these apps. Each app is queried at the package APIs of f-droid.org and IzzyOnDroid; apps not available there drop out automatically. Processor-specific version numbers (ABI) are taken into account so that no false updates are reported. Versions signed differently from the installed app don't count as updates, because Android won't install them over it; they are listed separately when you tap the indicator. For f-droid.org the app reads the signature from the end of the APK without downloading all of it. If it can't be determined, the update is reported.

**Play services and WebView:** Play services are explained [above](#how-does-the-app-know-what-is-up-to-date). For WebView the full version number that Google rolls out to at least half of the devices counts. If the installed one is older, the indicator turns red. If it is at least as new but Google is already rolling out an even newer one, it shows green “New version on the way”. Only if this source fails, Google's release notes with a 42-day waiting period are used as a fallback.

## Installing and updating

1. Under [Releases](https://github.com/schinfo/UpdateCockpit/releases) download the latest **UpdateCockpit-<build>.apk** (up to 1.31.0 it was called `SystemUpdate-<build>.apk`, up to 1.29 `SystemUpdate.apk`). Installations up to 1.31.0 no longer find new versions by themselves: install the APK there once by hand.
2. Open the file, allow “Install from this source”, **Install**.

Android may show a Play Protect warning because the app does not come from the Play Store.

**Self-update:** The app checks GitHub for a newer version when it opens and whenever you return to it, at most every 30 minutes, immediately when you tap ⟳. If there is one, a notice with **Update** and **Later** appears at the top. “Later” hides exactly this version; only the next one will be shown again. The first time, Android asks whether the app may install other apps.

**Receive test versions:** In the ⋮ menu you can switch whether the app also offers test versions (pre-releases from test branches) or only regular versions. Without a setting: if a test version is currently installed, the switch is on, otherwise off.

## External services queried

| Service | Purpose |
|---|---|
| `vas.samsungapps.com` (Samsung) | Is there an update for a Samsung app? |
| `fota-cloud-dn.ospserver.net` (Samsung) | Latest firmware for model and region, plus the same model in other regions (Samsung devices only, at most every 6 hours) |
| `galaxystore.samsung.com/api/detail/…` (Samsung) | Galaxy Store version for apps from other vendors |
| `f-droid.org/api/v1/packages/…` | Latest version of an F-Droid app |
| `f-droid.org/repo/entry.json` | Is there a new package list? |
| `f-droid.org/repo/<package>_<version>.apk` | Signature of a newer version (only a small part of the file) |
| `f-droid.org/repo/…` / `github.com/Droid-ify/client` | Download Droid-ify if it is missing |
| `apt.izzysoft.de/fdroid/repo/index-v1.json` | IzzyOnDroid package list (at most every 2 hours, otherwise only an ETag check) |
| `izzy.zw.is`, `izzy.binsky.dev` | Mirror servers for the IzzyOnDroid package list, only if IzzyOnDroid does not respond |
| `support.google.com` (release notes) | Released versions of Play services and WebView |
| `versionhistory.googleapis.com` | Released and rolled-out Chrome/WebView versions |
| `api.github.com` / `github.com` | New version of this app (self-update) |
| `security.samsungmobile.com` (Samsung) | Official update cycle of the device (Samsung devices only, at most weekly) |
| `storage.googleapis.com/play_public/supported_devices.csv` (Google) | Marketing name for the model number, only if the device name was renamed (once) |

No personal data is sent, only package names, version numbers, device model, Android version and country codes (mobile, Samsung). Where Samsung requires a device ID, the app sends random values.

## Known limitations

- **Play Store:** Google gives other apps no way to query available app updates. That's why there is no indicator there, only the jump to “Manage apps”.
- **Play services, WebView, Play system update:** Google does not tell other apps whether an update is ready for exactly this device. Only the Play Store or the update page in the settings is authoritative. Details under [How does the app know what is “up to date”?](#how-does-the-app-know-what-is-up-to-date)
- **Galaxy Store query:** The Samsung API is unofficial. If Samsung changes it, the indicator turns grey (“Cannot check”).
- **Jumps into other apps:** They may change with updates of those apps. Then you land on the start page instead of the updates. For the Galaxy Store this can be changed in the menu.

## Version history

The detailed version history is kept in German only: [Versionsgeschichte](README.md#versionsgeschichte). Release notes on the [Releases](https://github.com/schinfo/UpdateCockpit/releases) page are also in German.
