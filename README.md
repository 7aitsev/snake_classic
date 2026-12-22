<img src="res/mipmap-xxxhdpi/ic_launcher.png" alt="Snake Classic icon" width="96" height="96">

# Snake Classic

A simple and addictive version of the classic snake game for Android, with a
neon retro look. It runs on Android 5.0 and above.

## Rules

You control a snake crawling around a walled field. Swipe in the direction you
want it to turn.

- Each fruit you eat is worth 10 points and makes the snake one cell longer.
- The game is over if the snake runs into a wall or its own body.
- Fill the whole field with the snake, and you win.

It's easy at first, but the longer the snake gets, the harder it is to steer.

## Features

- Swipe controls and a pause button
- High scores: the ten best results, one per player, kept on the device
- Chiptune-like music and sound effects, which can be turned off in the menu
- Animated menu background that shifts as you tilt the device
- English and Russian languages
- Landscape orientation in the menu (the game itself is portrait only)
- A hidden Easter egg :)

## Screenshots

### Menu

<table>
  <tr>
    <td><img src="screenshots/menu_0_en.png" alt="menu, portrait, English" width="240" height="400"></td>
    <td><img src="screenshots/menu_1_en.png" alt="menu, landscape, English" width="400" height="240"></td>
  </tr>
</table>

### Gameplay

<table>
  <tr>
    <td><img src="screenshots/game_0_en.png" alt="start screen, English" width="240" height="400"></td>
    <td><img src="screenshots/game_1_en.png" alt="beginning of a game, English" width="240" height="400"></td>
    <td><img src="screenshots/game_2_en.png" alt="long snake late in a game, English" width="240" height="400"></td>
  </tr>
</table>

### Dialogs

<table>
  <tr>
    <td><img src="screenshots/dialog_0_en.png" alt="&quot;You win&quot; dialog, English" width="240" height="400"></td>
    <td><img src="screenshots/dialog_1_en.png" alt="&quot;Game over&quot; dialog, English" width="240" height="400"></td>
  </tr>
</table>

### Russian localization

<table>
  <tr>
    <td><img src="screenshots/menu_0_ru.png" alt="menu, portrait, Russian" width="240" height="400"></td>
    <td><img src="screenshots/dialog_0_ru.png" alt="quit confirmation dialog, Russian" width="240" height="400"></td>
  </tr>
</table>

## Building

You need JDK 17 or newer and the Android SDK with API level 36. Point
`ANDROID_HOME` (or `sdk.dir` in `local.properties`) to the SDK, then run:

```bash
./gradlew assembleDebug
```

The APK appears in `build/outputs/apk/debug/`. To install it on a connected
device, run `./gradlew installDebug`.

## Credits

The [Press Start 2P](assets/pressstart2p.ttf) font is designed by
[codeman38](http://www.zone38.net/) and licensed under the SIL Open Font License.
