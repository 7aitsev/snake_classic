package com.example.snakeclassic;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.view.SurfaceHolder;

import java.util.concurrent.TimeUnit;

/**
 * Game's thread that periodically updates snake's and fruit's state
 * and then draws everything on the GameView using Canvas
 * Created by Maxim on 10.04.2015.
 */
class GameThread extends Thread {
  private InterField field;
  private InterField.Snake snake;
  private InterField.Fruit fruit;

  /*
   * State-tracking constants
   */
  public static final byte STATE_LOSE = 1,
                           STATE_PAUSE = 2,
                           STATE_READY = 3,
                           STATE_RUNNING = 4,
                           STATE_WIN = 5;
  /*
   * Other constants
   */
  private static final String KEY_GAME_TIME = "gameTime",
                              KEY_GAME_START_TIME = "gameStartTime",
                              KEY_PREV_TIME = "prevTime",
                              KEY_HEIGHT = "height",
                              KEY_WIDTH = "width",
                              KEY_SCALE = "scale",
                              KEY_MODE = "mode",
                              KEY_FIELD = "field",
                              KEY_GOD_MODE = "godMode",
                              KEY_PERIODICITY = "periodicity";
  /** keys of the data which is sent along with a TOUCH_INFO message */
  public static final String KEY_SCORE = "score",
                             KEY_TIME = "time";
  /** keys of the data which is sent along with a TOUCH_DIALOG message */
  public static final String KEY_RESULT_SCORE = "resultScore",
                             KEY_RESULT_TIME = "resultTime",
                             KEY_RESULT_EASTER_EGG = "resultEasterEgg";

  private final SurfaceHolder surfaceHolder;
  private final Bitmap wall_pic,
                       body_pic,
                       fruit_pic;

  /**
   * Message handler used by thread to interact with TextView(s) or to show
   * dialogs
   */
  private Handler handler;
  /** sound effects, null if the game is silent */
  private Sounds sounds;

  /** Indicate whether the surface has been created and is ready to draw */
  private boolean running,
                  inBackground,
                  activityPaused;
  private final Object runLock = new Object();

  /** The state of the game. One of READY, RUNNING, PAUSE, LOSE, or WIN */
  private byte mode;
  private boolean godMode = false;

  private static final int N = 12, M = 17;
  private float W, H, SCALE;

  private long prevTime, gameStartTime, gameTime;
  private static final short PERIODICITY = 250, // when game runs in normal mode
                             FAST_PERIODICITY = 0; // while an Easter Egg runs
  private short periodicity = PERIODICITY;

  public GameThread(SurfaceHolder surfaceHolder, Context context) {
    this.surfaceHolder = surfaceHolder;
    Resources resources = context.getResources();

    wall_pic = BitmapFactory.decodeResource(resources, R.drawable.wall);
    body_pic = BitmapFactory.decodeResource(resources, R.drawable.snake);
    fruit_pic = BitmapFactory.decodeResource(resources, R.drawable.fruit);

    field = new InterField(N, M);
    snake = field.getSnake();
    fruit = field.getFruit();
  }

  void setHandler(Handler h) {
    handler = h;
  }

  void setSounds(Sounds s) {
    sounds = s;
  }

  private long getMillis(long t) {
    return TimeUnit.MILLISECONDS.convert(t, TimeUnit.NANOSECONDS);
  }

  public InterField.Snake getSnake() {
    return snake;
  }

  public void doStart() {
    synchronized (surfaceHolder) {
      gameTime = 0L;
      gameStartTime = prevTime = getMillis(System.nanoTime());
      setState(STATE_RUNNING);
      fruit.newFruit();
    }
  }

  public void resetGame() {
    synchronized (surfaceHolder) {
      field = new InterField(N, M);
      snake = field.getSnake();
      fruit = field.getFruit();
      gameTime = 0L;

      showScoreAndTime();
      setState(STATE_READY);
    }
  }

  /**
   * Used to signal the thread whether it should be running or not.
   * Passing true allows the thread to run; passing false will shut it down
   * if it's already running. Calling start() after this was most recently
   * called with false will result in an immediate shutdown.
   * @param b true to run, false to shut down
   */
  public void setRunning(boolean b) {
    synchronized (runLock) {
      running = b;
      if(!b)
        runLock.notifyAll(); // the thread may be waiting in background
    }
  }

  public void setState(byte mode) {
    synchronized (surfaceHolder) {
      this.mode = mode;
    }
  }

  public byte getGameState() {
    synchronized (surfaceHolder) {
      return mode;
    }
  }

  public Bundle saveState(Bundle map) {
    synchronized (surfaceHolder) {
      if(map != null) {
        map.putLong(KEY_GAME_TIME, gameTime);
        map.putLong(KEY_GAME_START_TIME, gameStartTime);
        map.putLong(KEY_PREV_TIME, prevTime);
        map.putFloat(KEY_HEIGHT, H);
        map.putFloat(KEY_WIDTH, W);
        map.putFloat(KEY_SCALE, SCALE);
        map.putByte(KEY_MODE, mode);
        map.putParcelable(KEY_FIELD, field);
        map.putBoolean(KEY_GOD_MODE, godMode);
        map.putShort(KEY_PERIODICITY, periodicity);
      }
    }
    return map;
  }

  public void restoreState(Bundle savedState) {
    synchronized (surfaceHolder) {
      setState(STATE_PAUSE);
      // restore data from Bundle
      gameTime = savedState.getLong(KEY_GAME_TIME);
      gameStartTime = savedState.getLong(KEY_GAME_START_TIME);
      prevTime = savedState.getLong(KEY_PREV_TIME);
      H = savedState.getFloat(KEY_HEIGHT);
      W = savedState.getFloat(KEY_WIDTH);
      SCALE = savedState.getFloat(KEY_SCALE);
      mode = savedState.getByte(KEY_MODE);
      field = savedState.getParcelable(KEY_FIELD);
      snake = field.getSnake();
      fruit = field.getFruit();
      godMode = savedState.getBoolean(KEY_GOD_MODE);
      periodicity = savedState.getShort(KEY_PERIODICITY);

      // initialize score and time on the game's activity
      showScoreAndTime();
    }
  }

  public void setGameFieldSizes(int w, int h) {
    SCALE = (float)(w-1)/(float)N;
    while((H = SCALE*M) > h) {
      SCALE -= 0.1;
    }
    W = SCALE*N;
  }

  /** @param time duration in milliseconds */
  static String formatTime(long time) {
    return String.format("%02d:%02d",
        TimeUnit.MINUTES.convert(time, TimeUnit.MILLISECONDS),
        TimeUnit.SECONDS.convert(time, TimeUnit.MILLISECONDS) % 60);
  }

  private void showScoreAndTime() {
    Message msg = handler.obtainMessage(ActSnakeGame.TOUCH_INFO);
    Bundle b = new Bundle();
    String score = String.format("%d", snake.getScore());
    String time = formatTime(gameTime);
    b.putString(KEY_SCORE, score);
    b.putString(KEY_TIME, time);
    msg.setData(b);
    handler.sendMessage(msg);
  }

  private void updateScoreAndTime() {
    long now = getMillis(System.nanoTime());
    gameTime = now - gameStartTime;
    showScoreAndTime();
  }

  private void updatePhysics() {
    long now = getMillis(System.nanoTime());

    // Do nothing if prevTime is in the future
    if(prevTime > now) return;

    long elapsedTime = now - prevTime;
    if(elapsedTime > periodicity) {
      int size = snake.size;
      if(godMode)
        snake.easyWin();
      else
        snake.tick();
      // the Easter Egg moves every frame, which would be just noise
      if(sounds != null && !godMode) {
        if(snake.size > size)
          sounds.eat();
        else
          sounds.step();
      }
      updateScoreAndTime();
      prevTime = now;
    }

    byte state = snake.checkState();
    if(state != 0) {
      setState(state);
      sendResult(state);
      if(state == STATE_WIN) {
        periodicity = PERIODICITY;
        godMode = false;
      }
      //setRunning(false); // never do this!
    }
  }

  private void sendResult(byte state) {
    Message m = handler.obtainMessage(ActSnakeGame.TOUCH_DIALOG);
    m.arg1 = (int) state;
    Bundle b = new Bundle();
    b.putInt(KEY_RESULT_SCORE, snake.getScore());
    b.putLong(KEY_RESULT_TIME, gameTime);
    b.putBoolean(KEY_RESULT_EASTER_EGG, godMode);
    m.setData(b);
    handler.sendMessage(m);
  }

  private void sendMsg(byte to, byte extra) {
    Message m = handler.obtainMessage(to);
    m.arg1 = (int) extra;
    handler.sendMessage(m);
  }

//  void drawField(Canvas canvas) {
//    p.setColor(resources.getColor(R.color.light_purple));
//    for(float i = 0; i <= W; i += SCALE) {
//      canvas.drawLine(i, 0, i, H, p);
//    }
//    for(float i = 0; i<=H; i+=SCALE) {
//      canvas.drawLine(0, i, W, i, p);
//    }
//  }

  private void drawFence(Canvas canvas) {
    for(float i = 0; i < W-SCALE/2; i += SCALE) {
      canvas.drawBitmap(wall_pic, null, new RectF(i, 0, i+SCALE, SCALE), null);
      canvas.drawBitmap(wall_pic, null, new RectF(i, H-SCALE, i+SCALE, H), null);
    }
    for(float i = 0; i < H-SCALE/2; i += SCALE) {
      canvas.drawBitmap(wall_pic, null, new RectF(0, i, SCALE, i+SCALE), null);
      canvas.drawBitmap(wall_pic, null, new RectF(W-SCALE, i, W, i+SCALE), null);
    }
  }

  private void drawSnake(Canvas canvas) {
    for(int i = 0; i < snake.size; ++i) {
      canvas.drawBitmap(body_pic, null, new RectF(
          (float)(snake.s[i].x)*SCALE,
          (float)(snake.s[i].y)*SCALE,
          (float)(snake.s[i].x+1)*SCALE,
          (float)(snake.s[i].y+1)*SCALE), null);
    }
  }

  private void drawFruit(Canvas canvas) {
    canvas.drawBitmap(fruit_pic, null, new RectF(
        (float)(fruit.x+0.1)*SCALE, (float)(fruit.y+0.1)*SCALE,
        (float)(fruit.x+0.9)*SCALE, (float)(fruit.y+0.9)*SCALE), null);
  }

  private void display(Canvas canvas) {
    canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR);
    //drawField(canvas);
    drawFence(canvas);
    drawSnake(canvas);
    drawFruit(canvas);
  }

  @Override
  public void run() {
    while(running) {
      synchronized (runLock) {
        while(running && (inBackground || activityPaused)) {
          try {
            runLock.wait();
          } catch (final InterruptedException e) {
            // Ignore error here
          }
        }
        if(!running) return;
      }
      Canvas canvas = null;
      try {
        canvas = surfaceHolder.lockCanvas(null);
        if(canvas == null) continue;
        synchronized (surfaceHolder) {
          if(mode == STATE_RUNNING)
            updatePhysics();
          synchronized (runLock) {
            if(running)
              display(canvas);
          }
        }
      } finally {
        if(canvas != null) {
          surfaceHolder.unlockCanvasAndPost(canvas);
        }
      }
    }
  }

  /**
   * Pauses the physics update, animation and saves interruption time
   */
  public void pause() {
    synchronized (surfaceHolder) {
      if(mode == STATE_RUNNING) {
        // prevTime is in the future while the delay after resuming lasts, keep
        // it then: the game time has not moved since
        prevTime = Math.max(prevTime, getMillis(System.nanoTime()));
        mode = STATE_PAUSE;
      }
    }
    sendMsg(ActSnakeGame.TOUCH_BUTTON_PAUSE, STATE_PAUSE);
  }

  /**
   * Resumes from a pause and offsets the gameStartTime according to a
   * waiting time
   */
  public void unpause() {
    synchronized (surfaceHolder) {
      // 300 is a delay after resuming
      long now = getMillis(System.nanoTime()) + 300;
      prevTime = now - prevTime; // waiting time
      gameStartTime += prevTime;
      prevTime = now;
    }
    setState(STATE_RUNNING);
    sendMsg(ActSnakeGame.TOUCH_BUTTON_PAUSE, STATE_RUNNING);
  }

  public void setInBackground(boolean b) {
    synchronized (runLock) {
      inBackground = b;
      if(!b)
        runLock.notifyAll();
    }
  }

  /**
   * Stops drawing while the activity is paused. The surface is destroyed only
   * after the window is hidden, and drawing to it until then blocks the main
   * thread, which is shared with the menu, so the menu freezes.
   * @param b true when the activity is paused, false when it's resumed
   */
  public void setActivityPaused(boolean b) {
    synchronized (runLock) {
      activityPaused = b;
      if(!b)
        runLock.notifyAll();
    }
  }

  public boolean isInBackground() {
    synchronized (runLock) {
      return inBackground;
    }
  }

  public void runEasterEgg() {
    synchronized (surfaceHolder) {
      periodicity = FAST_PERIODICITY;
      godMode = true;
      gameTime = 0L;
      gameStartTime = prevTime = getMillis(System.nanoTime());
      snake.prepareForEasyWin();
    }
  }
}