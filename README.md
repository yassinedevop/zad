<p align="center"><img src="docs/img/hero.png" alt="زاد: three phones showing the feed, a poem and the full-screen view" width="100%"></p>

<h1 align="center">زاد · Zad</h1>

<p align="center"><b>Your thumb is going to scroll anyway. Give it something worth stopping for.</b></p>

<p align="center">
  <img alt="Android 8+" src="https://img.shields.io/badge/Android-8%2B-0F5B45">
  <img alt="Kotlin and Jetpack Compose" src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-0F5B45">
  <img alt="Works offline" src="https://img.shields.io/badge/works-offline-0F5B45">
  <img alt="No ads, no tracking" src="https://img.shields.io/badge/ads%20%26%20tracking-none-0F5B45">
</p>

You open Instagram for a minute. Forty minutes later you feel worse.

**Zad keeps the habit and changes the food.** It has the same endless feed, stories and full-screen swipes, filled with Ibn al-Qayyim, Ibn Rajab, Ibn al-Jawzi, Ibn Taymiyya and the great poets of zuhd. *Zad* (زاد) means provision for a journey.

<img src="docs/img/feed.png" alt="Scroll without the regret" width="100%">

## Why you'll keep it

| | |
|---|---|
| **It never runs out** | An endless feed of 530 sayings and poems that learns which topics move you. |
| **It's real** | Every quote is copied word for word from a digitised classical book and cites its page. Tap to open the book there, highlighted. |
| **It's a whole library** | 25 full books and diwans in your pocket, from *al-Fawa'id* to *Lata'if al-Ma'arif*. |
| **It gives you pauses** | Every few posts, the feed stops for dhikr or an honest question to yourself. |
| **It's private** | No account, no ads, no public like counts. The app doesn't even have internet permission. |

<img src="docs/img/swipe.png" alt="One thought at a time" width="100%">

<img src="docs/img/explore.png" alt="Find what your heart needs" width="100%">

<img src="docs/img/widget.png" alt="One saying, on your home screen" width="100%">

## And the little things

- One saying a day as a notification, at the time you choose
- Poems set in the classical two-sided layout
- Share any card as a finished image
- Private notes on whatever wakes something in you
- Light and dark themes, adjustable text size, one-file backup

## Can I trust the quotes?

That question shaped the whole app.

- Nothing is typed from memory. The build **fails** if a quote isn't found word for word in its source, and a second script checks each one against the raw book and page.
- 168 posts were selected individually. The other 362 were picked automatically, are labelled that way in the app, and can be turned off.
- When an author is quoting someone else, the speaker is credited.
- Much of the diwan of al-Shafi'i is only *attributed* to him, and the app says so.
- Hadiths inside the books are not graded here, and digital texts contain typos. Check a printed edition before quoting.

## Get it

**[⬇ Download the APK](https://github.com/yassinedevop/zad/releases/latest)**, open it on your Android phone (8 or newer) and allow the install.

Or build it yourself:

```bash
git clone https://github.com/yassinedevop/zad.git && cd zad/android
./gradlew :app:assembleRelease        # needs the Android SDK
adb install -r app/build/outputs/apk/release/app-release.apk
```

The interface is in Arabic.

<details>
<summary><b>For developers</b></summary>

- `android/`: the native app, Kotlin and Jetpack Compose
- `sources/`: the original texts
- `tools/`: `curated.txt` and `poems.txt` point to passages; `build.py` extracts them; `verify.py` checks them
- `web/`: the generated data, plus an earlier browser version (`python3 serve.py`)

```bash
python3 tools/build.py && python3 tools/verify.py   # after changing quotes
cd android && ./gradlew :app:testDebugUnitTest      # app tests
```

In `curated.txt`, `| name` at the end of a line credits someone the author is quoting. `ERRATA` in `build.py` holds the only hand corrections: two digitisation slips in al-Shafi'i's diwan.

Release builds use your own debug key, so updates must be built on the same computer.

</details>

## Credits

- **Texts:** [OpenITI](https://github.com/OpenITI), [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/). The extracted texts here keep that licence: non-commercial, with credit, shared alike.
- **Photos:** public domain, listed in [`photo-credits.json`](android/photo-credits.json)
- **Fonts:** Amiri and IBM Plex Sans Arabic, [SIL Open Font License](web/fonts/OFL.txt)

<p align="center"><sub>Screens are from the real app, placed in illustrated frames. The widget scene is a mockup.</sub></p>
