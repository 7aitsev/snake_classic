package com.example.snakeclassic;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * The player's preferences, which are kept on the device
 */
final class Settings {
  private static final String PREFS_NAME = "settings",
                              KEY_SOUND = "sound";

  private Settings() {}

  private static SharedPreferences prefs(Context context) {
    return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
  }

  /** @return whether the music and the sound effects are on */
  static boolean isSoundOn(Context context) {
    return prefs(context).getBoolean(KEY_SOUND, true);
  }

  static void setSoundOn(Context context, boolean on) {
    prefs(context).edit().putBoolean(KEY_SOUND, on).apply();
  }
}
