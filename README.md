# Pestañas

**English** · [Español](README.es.md)

Edge gestures that let you use your phone with one hand. For Android 9 or later, with no root and no ads. *Pestañas* is Spanish for "tabs".

<p>
<img src="capturas/en/principal.png" width="190" alt="Main screen">
<img src="capturas/animacion.png" width="190" alt="Wave of color while swiping">
<img src="capturas/en/herramientas.png" width="190" alt="Quick tools panel">
<img src="capturas/donde-estan.png" width="190" alt="The six tabs lit up">
</p>

<img src="capturas/disenos.png" width="780" alt="The eight tab designs">

## Features

- Six tabs, three per side, with eight gestures each: straight, diagonal up, diagonal down, a long version of each, press and hold, and double tap.
- Eight tab designs: wave, pill, half moon, neon, dots, glass, arrow and classic.
- More than 50 actions: back, recents, flashlight, screenshot, crop, split screen, music, notes, open an app or a web page, and more.
- Quick tools panel with toggles, volume, brightness and music.
- Volume and brightness by sliding your finger.
- Virtual mouse to reach the far side of the screen.
- Different gestures in each app.
- An animation that shows which action will run. Colors can be hidden.
- English, Spanish, Portuguese and French.
- Settings backup, to move your setup to another phone.

## Install

1. Download `Pestanas.apk` from **Releases** and open it on your phone.
2. Open the app, tap **Turn on the service** and turn it on in Accessibility.
3. If you see "Restricted setting", open the app's info page, tap the ⋮ menu and choose **Allow restricted settings**. Then repeat step 2.
4. On Xiaomi, Redmi and POCO phones, turn on autostart, set battery to no restrictions and allow opening windows in the background.

If the system back gesture gets in the way of the tabs, switch to button navigation.

## Privacy

The app has no internet permission. See [PRIVACY.md](PRIVACY.md) for the permissions it uses and why.

## Build

You need JDK 17 or later, an API 34 `android.jar` and, on Ubuntu, `apt install aapt apksigner zipalign dalvik-exchange`.

```bash
ANDROID_JAR=/path/to/android.jar ./build.sh
```

The first build creates your own signing key. An APK signed with a different key won't install over the official one.
The tests in `test/` use Robolectric 4.14.

To add a language, copy `res/values/textos.xml` to `res/values-xx/`, translate it, and add the language to `T.java`.

---

Independent project, not affiliated with Samsung or Xiaomi.
