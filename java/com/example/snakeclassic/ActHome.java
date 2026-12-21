package com.example.snakeclassic;

import android.app.Activity;
import android.content.Intent;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.text.method.LinkMovementMethod;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.LinearInterpolator;
import android.view.animation.TranslateAnimation;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.ViewFlipper;

import java.util.Date;
import java.util.List;

/**
 * This activity houses the main menu of the game.
 * Holds the following navigation buttons:
 * # Play - start new game
 * # High Scores - the best results of the players
 * # Sound - turns the music and the sound effects on or off
 * # Rules - short information for a player about how to play the game
 * # About - describes the game and contains other relevant information
 *
 * Created by Maxim Zaitsev on 08.04.2015.
 */
public class ActHome extends Activity
                     implements DialogConfirm.OnConfirmListener {
  private ViewFlipper mFlipper;
  private static final String KEY_DISPLAYED_LAYOUT = "layout",
                              KEY_BREAK_POINT = "breakPoint";
  /** how long the background dots take to fall by one tile, in milliseconds */
  private static final long DOTS_TILE_FALL_TIME = 400;
  // can be null if the player could not be created
  private MediaPlayer mp;
  private int currPos = 0;
  private boolean weakPause = false;
  private TiltParallax parallax;

  @Override
  public void onBackPressed() {
    if(mFlipper.getDisplayedChild() != 0)
      showLayout(R.id.layout_home);
    else
      super.onBackPressed();
  }

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.home);

    // manage MediaPlayer
    mp = MediaPlayer.create(getApplicationContext(), R.raw.main_theme);
    if(mp != null) {
      mp.setLooping(true);
      if(savedInstanceState != null) {
        mp.seekTo(savedInstanceState.getInt(KEY_BREAK_POINT));
      }
      if(Settings.isSoundOn(this))
        mp.start();
    }
    // the volume keys change the volume of the game rather than the ringer
    setVolumeControlStream(AudioManager.STREAM_MUSIC);

    // get pointer to a ViewFlipper from the layout
    mFlipper = (ViewFlipper) findViewById(R.id.layout_home_flipper);
    if(savedInstanceState != null)
      mFlipper.setDisplayedChild(savedInstanceState.getInt(KEY_DISPLAYED_LAYOUT));

    // make the link in the credits text clickable and highlighted
    TextView credits = (TextView) findViewById(R.id.credits);
    credits.setMovementMethod(LinkMovementMethod.getInstance());
    credits.setLinkTextColor(getResources().getColor(R.color.light_green));

    ((TextView) findViewById(R.id.txt_about))
        .setText(getString(R.string.txt_about, BuildConfig.VERSION_NAME));

    // make background animation: the dots slide down by exactly one tile and
    // start over. The pattern repeats every tile, so the restart can't be
    // seen and the dots seem to fall endlessly, with no seam on any screen
    ImageView dots = (ImageView) findViewById(R.id.bg_dots);
    int tile = dots.getDrawable().getIntrinsicHeight();
    Animation falling = new TranslateAnimation(0, 0, 0, tile);
    falling.setDuration(DOTS_TILE_FALL_TIME);
    falling.setInterpolator(new LinearInterpolator());
    falling.setRepeatCount(Animation.INFINITE);
    dots.startAnimation(falling);

    // shift the background slightly when the device is tilted; the dots
    // move further than the backdrop behind them, which gives some depth
    parallax = new TiltParallax(this,
        -getResources().getDimension(R.dimen.bg_parallax_margin),
        new View[] {findViewById(R.id.bg), dots},
        new float[] {0.5f, 1f});

    // set listeners
    final Button but_play = (Button) findViewById(R.id.but_play);
    but_play.setOnClickListener(new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        startActivity(new Intent(ActHome.this, ActSnakeGame.class));
      }
    });
    final Button but_scores = (Button) findViewById(R.id.but_high_scores);
    but_scores.setOnClickListener(new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        showLayout(R.id.layout_high_scores);
      }
    });

    final Button but_reset = (Button) findViewById(R.id.but_reset);
    but_reset.setOnClickListener(new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        DialogConfirm.newInstance(R.string.txt_reset)
            .show(getFragmentManager(), "confirm");
      }
    });

    final Button but_rules = (Button) findViewById(R.id.but_rules);
    but_rules.setOnClickListener(new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        showLayout(R.id.layout_rules);
      }
    });
    final Button but_about = (Button) findViewById(R.id.but_about);
    but_about.setOnClickListener(new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        showLayout(R.id.layout_about);
      }
    });
    final Button but_sound = (Button) findViewById(R.id.but_sound);
    showSoundState(but_sound);
    but_sound.setOnClickListener(new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        boolean on = !Settings.isSoundOn(ActHome.this);
        Settings.setSoundOn(ActHome.this, on);
        showSoundState(but_sound);
        if(mp != null) {
          if(on)
            mp.start();
          else
            pauseMusic();
        }
      }
    });
  }

  /**
   * Pausing a player that has never been started (the sound was off) is an
   * illegal call: the player goes into the error state and never plays again
   */
  private void pauseMusic() {
    if(mp.isPlaying())
      mp.pause();
  }

  private void showSoundState(Button but_sound) {
    but_sound.setText(Settings.isSoundOn(this)
        ? R.string.but_sound_on : R.string.but_sound_off);
  }

  /** Shows the child of the ViewFlipper with the given id */
  private void showLayout(int id) {
    mFlipper.setDisplayedChild(mFlipper.indexOfChild(findViewById(id)));
  }

  /** Fills the "High scores" screen with the saved records */
  private void showHighScores() {
    List<HighScores.Record> records = new HighScores(this).getRecords();
    ViewGroup list = (ViewGroup) findViewById(R.id.high_scores_list);
    list.removeAllViews();
    java.text.DateFormat dateFormat = DateFormat.getDateFormat(this);
    int place = 0;
    for(HighScores.Record r : records) {
      View item = getLayoutInflater()
          .inflate(R.layout.high_scores_item, list, false);
      setText(item, R.id.item_place, String.format("%2d.", ++place));
      setText(item, R.id.item_name, r.name);
      setText(item, R.id.item_score, String.format("%d", r.score));
      setText(item, R.id.item_time, GameThread.formatTime(r.time));
      setText(item, R.id.item_date, dateFormat.format(new Date(r.date)));
      list.addView(item);
    }
    boolean empty = records.isEmpty();
    findViewById(R.id.high_scores_empty)
        .setVisibility(empty ? View.VISIBLE : View.GONE);
    findViewById(R.id.but_reset)
        .setVisibility(empty ? View.INVISIBLE : View.VISIBLE);
  }

  private static void setText(View parent, int id, String text) {
    ((TextView) parent.findViewById(id)).setText(text);
  }

  /** The player has agreed to delete all the records */
  @Override
  public void onConfirm() {
    new HighScores(this).clear();
    showHighScores();
  }

  @Override
  protected void onSaveInstanceState(Bundle outState) {
    super.onSaveInstanceState(outState);
    outState.putInt(KEY_DISPLAYED_LAYOUT, mFlipper.getDisplayedChild());
    outState.putInt(KEY_BREAK_POINT, currPos);
  }

  @Override
  protected void onResume() {
    super.onResume();
    if(mp != null && !mp.isPlaying() && Settings.isSoundOn(this)) {
      if(weakPause)
        mp.seekTo(currPos);
      else
        mp.seekTo(0);
      mp.start();
    }
    parallax.start();
    // there may be a new record after a game
    showHighScores();
  }

  @Override
  protected void onPause() {
    super.onPause();
    parallax.stop();
    if(mp != null) {
      pauseMusic();
      currPos = mp.getCurrentPosition();
    }
    weakPause = true;
  }

  @Override
  protected void onStop() {
    super.onStop();
    weakPause = false;
  }

  @Override
  protected void onDestroy() {
    super.onDestroy();
    if(mp != null) {
      mp.release();
      mp = null;
    }
  }
}