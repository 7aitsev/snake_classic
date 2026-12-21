package com.example.snakeclassic;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;

/**
 * Sound effects of the game. The methods may be called from the game's thread
 * while the activity releases the sounds, so the pool is guarded by a lock.
 */
final class Sounds {
  private final Object lock = new Object();
  private SoundPool pool;
  private final int step1, step2, eat;
  private boolean nextStepFirst = true;
  private volatile boolean enabled = true;

  Sounds(Context context) {
    pool = new SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build())
        .build();
    step1 = pool.load(context, R.raw.step1, 1);
    step2 = pool.load(context, R.raw.step2, 1);
    eat = pool.load(context, R.raw.eats_food, 1);
  }

  void setEnabled(boolean enabled) {
    this.enabled = enabled;
  }

  /** The snake made a move; the two step sounds take turns */
  void step() {
    play(nextStepFirst ? step1 : step2);
    nextStepFirst = !nextStepFirst;
  }

  /** The snake ate a fruit */
  void eat() {
    play(eat);
  }

  private void play(int id) {
    if(!enabled) return;
    synchronized (lock) {
      // a sound that is still loading is skipped silently
      if(pool != null)
        pool.play(id, 1f, 1f, 1, 0, 1f);
    }
  }

  void release() {
    synchronized (lock) {
      if(pool != null) {
        pool.release();
        pool = null;
      }
    }
  }
}
