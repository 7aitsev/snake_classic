package com.example.snakeclassic;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The best results, which are kept on the device. A higher score ranks higher,
 * then a shorter game; if both are equal, the older record stays higher.
 * There is only one record per name, the best one, and names ignore the case.
 */
final class HighScores {
  private static final int MAX_SIZE = 10;
  private static final String PREFS_NAME = "highScores",
                              KEY_RECORDS = "records",
                              KEY_NAME = "name",
                              KEY_SCORE = "score",
                              KEY_TIME = "time",
                              KEY_DATE = "date";

  static final class Record {
    final String name;
    final int score;
    /** duration of the game and the moment it ended, both in milliseconds */
    final long time, date;

    Record(String name, int score, long time, long date) {
      this.name = name.trim().toUpperCase(Locale.ROOT);
      this.score = score;
      this.time = time;
      this.date = date;
    }

    boolean isBeatenBy(int score, long time) {
      return score > this.score || (score == this.score && time < this.time);
    }
  }

  private final SharedPreferences prefs;

  HighScores(Context context) {
    prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
  }

  /** @return the records, the best one goes first */
  List<Record> getRecords() {
    List<Record> records = new ArrayList<>();
    try {
      JSONArray array = new JSONArray(prefs.getString(KEY_RECORDS, "[]"));
      for(int i = 0; i < array.length(); ++i) {
        JSONObject o = array.getJSONObject(i);
        Record r = new Record(o.getString(KEY_NAME), o.getInt(KEY_SCORE),
            o.getLong(KEY_TIME), o.getLong(KEY_DATE));
        // the best ones go first, so any further record of the name is worse
        if(find(records, r.name) == null)
          records.add(r);
      }
    } catch (JSONException e) {
      e.printStackTrace();
    }
    return records;
  }

  private static Record find(List<Record> records, String name) {
    for(Record r : records) {
      if(r.name.equals(name)) return r;
    }
    return null;
  }

  /**
   * @return the record of the same player which the given one doesn't beat, or
   *         null if there is no such record
   */
  Record getUnbeaten(Record record) {
    Record best = find(getRecords(), record.name);
    return best == null || best.isBeatenBy(record.score, record.time)
        ? null : best;
  }

  /**
   * @return the place, starting from 1, which the result would take, or 0 if
   *         it isn't good enough to be recorded
   */
  int getPlace(int score, long time) {
    if(score <= 0) return 0;
    int place = 1;
    for(Record r : getRecords()) {
      if(!r.isBeatenBy(score, time))
        ++place;
    }
    return place <= MAX_SIZE ? place : 0;
  }

  /** Does nothing if the result is not good enough, even for its player */
  void add(Record record) {
    int place = getPlace(record.score, record.time);
    if(place == 0 || getUnbeaten(record) != null) return;

    List<Record> records = getRecords();
    // the previous record of the player is below, so the place doesn't change
    records.remove(find(records, record.name));
    records.add(place - 1, record);
    if(records.size() > MAX_SIZE)
      records.remove(MAX_SIZE);

    JSONArray array = new JSONArray();
    try {
      for(Record r : records) {
        array.put(new JSONObject()
            .put(KEY_NAME, r.name)
            .put(KEY_SCORE, r.score)
            .put(KEY_TIME, r.time)
            .put(KEY_DATE, r.date));
      }
    } catch (JSONException e) {
      // only NaN and infinite numbers are rejected, there are none here
      throw new IllegalStateException(e);
    }
    prefs.edit().putString(KEY_RECORDS, array.toString()).apply();
  }

  void clear() {
    prefs.edit().remove(KEY_RECORDS).apply();
  }
}
