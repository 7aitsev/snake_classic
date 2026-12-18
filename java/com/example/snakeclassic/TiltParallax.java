package com.example.snakeclassic;

import android.app.Activity;
import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.view.Display;
import android.view.Surface;
import android.view.View;

/**
 * Shifts views slightly as the device is tilted, like a parallax wallpaper.
 *
 * Whatever angle the device is held at counts as neutral: the neutral angle
 * slowly follows the current one, so only changes in tilt move the views,
 * and they drift back to the centre once the device is held still again.
 *
 * The views must be larger than the screen by the maximum shift on every
 * side, otherwise their edges show up when they move.
 */
class TiltParallax implements SensorEventListener {
  /** Change in tilt that moves a view by the full offset, in radians */
  private static final float MAX_TILT = (float) Math.toRadians(20);
  /** Time constant of the sensor noise filter, in seconds */
  private static final float SMOOTHING_TIME = 0.1f;
  /** Time constant of the neutral angle following the current one, in seconds */
  private static final float RECENTER_TIME = 1.5f;
  /** 1 shifts the views towards the lowered edge, -1 away from it */
  private static final int DIRECTION = 1;

  private final SensorManager sensorManager;
  private final Sensor sensor; // null if the device has no suitable sensor
  private final Display display;
  private final float maxOffset;
  private final View[] views;
  private final float[] depths;

  private final float[] rotation = new float[9];
  /** Smoothed "up" direction in screen coordinates */
  private final float[] up = new float[3];
  /** Neutral "up" direction in screen coordinates */
  private final float[] neutral = new float[3];
  private boolean hasReading = false;
  private long lastTimestamp;

  /**
   * @param maxOffset the largest shift of a view with depth 1, in pixels
   * @param views the views to move
   * @param depths how much each view moves relative to maxOffset
   */
  TiltParallax(Activity activity, float maxOffset, View[] views,
               float[] depths) {
    sensorManager =
        (SensorManager) activity.getSystemService(Context.SENSOR_SERVICE);
    sensor = pickSensor(sensorManager);
    display = activity.getWindowManager().getDefaultDisplay();
    this.maxOffset = maxOffset;
    this.views = views;
    this.depths = depths;
  }

  private static Sensor pickSensor(SensorManager sm) {
    if(sm == null)
      return null;
    // the gyroscope-based one is the smoothest, the others are fallbacks
    int[] types = {Sensor.TYPE_GAME_ROTATION_VECTOR, Sensor.TYPE_GRAVITY,
                   Sensor.TYPE_ACCELEROMETER};
    for(int type : types) {
      Sensor s = sm.getDefaultSensor(type);
      if(s != null)
        return s;
    }
    return null;
  }

  void start() {
    if(sensor != null)
      sensorManager.registerListener(this, sensor,
          SensorManager.SENSOR_DELAY_GAME);
  }

  void stop() {
    if(sensor != null)
      sensorManager.unregisterListener(this);
    hasReading = false;
    applyOffset(0, 0);
  }

  @Override
  public void onSensorChanged(SensorEvent event) {
    // "up" in device coordinates
    float ux, uy, uz;
    if(event.sensor.getType() == Sensor.TYPE_GAME_ROTATION_VECTOR) {
      SensorManager.getRotationMatrixFromVector(rotation, event.values);
      ux = rotation[6];
      uy = rotation[7];
      uz = rotation[8];
    } else {
      ux = event.values[0];
      uy = event.values[1];
      uz = event.values[2];
    }

    // the device axes stay put when the screen rotates, so turn them into
    // screen axes: x to the right of the screen, y to its top
    float sx, sy;
    switch(display.getRotation()) {
      case Surface.ROTATION_90:  sx = -uy; sy =  ux; break;
      case Surface.ROTATION_180: sx = -ux; sy = -uy; break;
      case Surface.ROTATION_270: sx =  uy; sy = -ux; break;
      default:                   sx =  ux; sy =  uy; break;
    }
    float norm = (float) Math.sqrt(sx*sx + sy*sy + uz*uz);
    if(norm == 0)
      return;
    sx /= norm;
    sy /= norm;
    uz /= norm;

    if(!hasReading) {
      // whatever the angle is now, it is the neutral one
      up[0] = neutral[0] = sx;
      up[1] = neutral[1] = sy;
      up[2] = neutral[2] = uz;
      lastTimestamp = event.timestamp;
      hasReading = true;
      return;
    }

    // timestamps are in nanoseconds; cap the step in case events were late
    float dt = Math.min((event.timestamp - lastTimestamp) * 1e-9f, 0.1f);
    lastTimestamp = event.timestamp;
    if(dt <= 0)
      return;
    follow(up, sx, sy, uz, dt / SMOOTHING_TIME);
    follow(neutral, up[0], up[1], up[2], dt / RECENTER_TIME);

    // side-to-side and front-to-back tilt relative to the neutral angle
    float roll = (float) (Math.asin(clamp(up[0], 1))
        - Math.asin(clamp(neutral[0], 1)));
    float pitch = wrapAngle((float) (Math.atan2(up[1], up[2])
        - Math.atan2(neutral[1], neutral[2])));

    // lowering the left edge makes roll positive, lowering the top edge
    // makes pitch negative; screen y grows downwards
    float dx = -DIRECTION * clamp(roll / MAX_TILT, 1) * maxOffset;
    float dy = DIRECTION * clamp(pitch / MAX_TILT, 1) * maxOffset;
    applyOffset(dx, dy);
  }

  @Override
  public void onAccuracyChanged(Sensor sensor, int accuracy) {}

  private void applyOffset(float dx, float dy) {
    for(int i = 0; i < views.length; i++) {
      views[i].setTranslationX(dx * depths[i]);
      views[i].setTranslationY(dy * depths[i]);
    }
  }

  /** Moves v towards (x, y, z); steps is elapsed time / time constant */
  private static void follow(float[] v, float x, float y, float z,
                             float steps) {
    float k = 1 - (float) Math.exp(-steps);
    v[0] += (x - v[0]) * k;
    v[1] += (y - v[1]) * k;
    v[2] += (z - v[2]) * k;
  }

  private static float clamp(float v, float limit) {
    return Math.max(-limit, Math.min(limit, v));
  }

  private static float wrapAngle(float a) {
    if(a > Math.PI)
      return a - 2 * (float) Math.PI;
    if(a < -Math.PI)
      return a + 2 * (float) Math.PI;
    return a;
  }
}
