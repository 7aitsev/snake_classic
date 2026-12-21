package com.example.snakeclassic;

import android.graphics.Point;
import android.os.Parcel;
import android.os.Parcelable;

/**
 * Class that connects Snake and Fruit classes. For ease and better performance
 * Created by Maxim on 26.04.2015.
 */
public class InterField implements Parcelable {
  private final Snake snake;
  private final Fruit fruit;

  private final int n,
                    m,
                    snakeX = 3,
                    snakeY = 2;
  private int snakeLength,
              snakeSize = 3;


  private Point pivotA, pivotB, pivotC, pivotD;

  class Snake {
    public static final byte DOWN = 1,
                             LEFT = 2,
                             UP = 3,
                             RIGHT = 4;
    int dir = DOWN,      // snake's direction, applied on the next tick
        movedDir = DOWN, // direction of the last move that was made
        size;            // snake's size
    Point[] s;

    /**
     * The default snake's arrangement is top-down: it starts from x and y
     * coordinates and goes down to the head of the snake.
     */
    public Snake() {
      size = snakeSize;
      snakeLength = (n - 2) * (m - 2);
      s = new Point[snakeLength];
      for(int i = 0; i < snakeLength; ++i)
        s[i] = new Point();
      for(int i = 0; i < snakeSize; ++i) {
        s[i].x = snakeX;
        s[i].y = snakeY + snakeSize - 1 - i;
      }
    }

    public byte checkState() {
      if((s[0].x > n-2) || (s[0].y > m-2) || (s[0].x < 1) || (s[0].y < 1)) {
        return GameThread.STATE_LOSE;
      }

      if(size == snakeLength)
        return GameThread.STATE_WIN;

      for(int i = 2; i < size; ++i) {
        if(s[0].x == s[i].x && s[0].y == s[i].y) {
          return GameThread.STATE_LOSE;
        }
      }

      return 0;
    }

    public synchronized void tick() {
      for(int i = size - 1; i > 0; --i) {
        s[i].x = s[i - 1].x;
        s[i].y = s[i - 1].y;
      }

      movedDir = dir;
      switch(movedDir) {
        case DOWN: ++s[0].y; break;
        case LEFT: --s[0].x; break;
        case UP: --s[0].y; break;
        case RIGHT: ++s[0].x; break;
      }

      if(s[0].x == fruit.x && s[0].y == fruit.y) {
        ++size;
        s[size - 1].x = s[size - 2].x;
        s[size - 1].y = s[size - 2].y;
        fruit.newFruit();
      }
    }

    /**
     * Compares with the last move rather than with dir, because dir can change
     * several times between ticks and would let the snake turn back into itself
     */
    public synchronized void changeDir(int key) {
      if(key == movedDir || key % 2 != movedDir % 2)
        dir = key;
//      dir += key;
//      if((dir == 4) || (dir == -1)) {
//        dir = 4 - Math.abs(dir);
//      }
    }

    public int getScore() {
      return 10 * (size - snakeSize);
    }

    public void prepareForEasyWin() {
      pivotA = new Point(2, 1);
      pivotB = new Point(n - 2, m - 3 - (m % 2));
      pivotC = new Point(pivotB.x, pivotB.y + 1);
      pivotD = new Point(2, m - 2);

      for(int i = 0; i < size; ++i) {
        s[i].x = 0;
        s[i].y = 0;
      }
      size = snakeSize = 1;
      s[0].x = 1;
      s[0].y = 1;
    }

    public void easyWin() {
      if(s[0].x >= pivotA.x && s[0].x <= pivotB.x &&
         s[0].y >= pivotA.y && s[0].y <= pivotB.y) {
        if((s[0].y % 2 != 0) && (s[0].x != n - 2))
          dir = RIGHT;
        else if((s[0].y % 2 == 0) && (s[0].x != 2))
          dir = LEFT;
        else
          dir = DOWN;
      } else if(s[0].x <= pivotC.x && s[0].x >= pivotD.x &&
          s[0].y >= pivotC.y && s[0].y <= pivotD.y) {
        if(pivotC.y == pivotD.y)
          dir = LEFT;
        else if((s[0].x % 2 == 0) && (s[0].y != m - 2))
          dir = DOWN;
        else if((s[0].x % 2 != 0) && (s[0].y != m - 3))
          dir = UP;
        else
          dir = LEFT;
      } else if(s[0].x == 1 && s[0].y == 1)
        dir = RIGHT;
      else
        dir = UP;

      tick();
    }
  }

  class Fruit {
    int x, y;

    public Fruit() {
      x = y = -1;
    }

    void newFruit() {
      final int w = n - 2, h = m - 2;
      boolean[] taken = new boolean[w * h];
      int free = w * h;

      for(int i = 0; i < snake.size; ++i) {
        Point p = snake.s[i];
        if(p.x < 1 || p.x > w || p.y < 1 || p.y > h)
          continue;
        int cell = (p.y - 1) * w + (p.x - 1);
        if(!taken[cell]) {
          taken[cell] = true;
          --free;
        }
      }

      if(free == 0) {
        x = y = -1;
        return;
      }

      int k = (int) (Math.random() * free);
      for(int cell = 0; cell < taken.length; ++cell) {
        if(!taken[cell] && k-- == 0) {
          x = cell % w + 1;
          y = cell / w + 1;
          return;
        }
      }
    }
  }

  /**
   * @param N number of horizontal cells of the game field area (must be
   *          positive)
   * @param M number of vertical cells of the game field area (must be
   *          positive)
   */
  public InterField(int N, int M) {
    n = N; m = M;

    snake = new Snake();
    fruit = new Fruit();
  }

  public Snake getSnake() {
    return snake;
  }

  public Fruit getFruit() {
    return fruit;
  }

  // let's make it parcelable

  @Override
  public int describeContents() {
    return 0;
  }

  @Override
  public void writeToParcel(Parcel dest, int flags) {
    dest.writeInt(n);
    dest.writeInt(m);
    // save Snake's state
    dest.writeInt(snake.dir);
    dest.writeInt(snake.movedDir);
    dest.writeInt(snake.size);
    dest.writeInt(snakeSize);
    dest.writeParcelableArray(snake.s, Point.PARCELABLE_WRITE_RETURN_VALUE);
    // save Fruit's state
    dest.writeInt(fruit.x);
    dest.writeInt(fruit.y);
    // save pivot points to run Easter Egg
    dest.writeParcelable(pivotA, Point.PARCELABLE_WRITE_RETURN_VALUE);
    dest.writeParcelable(pivotB, Point.PARCELABLE_WRITE_RETURN_VALUE);
    dest.writeParcelable(pivotC, Point.PARCELABLE_WRITE_RETURN_VALUE);
    dest.writeParcelable(pivotD, Point.PARCELABLE_WRITE_RETURN_VALUE);
  }

  public static final Parcelable.Creator<InterField> CREATOR =
                  new Parcelable.Creator<InterField>() {
    @Override
    public InterField createFromParcel(Parcel in) {
      return new InterField(in);
    }
    @Override
    public InterField[] newArray(int size) {
      return new InterField[size];
    }
  };

  private InterField(Parcel source) {
    n = source.readInt();
    m = source.readInt();
    snake = new Snake();
    fruit = new Fruit();
    snake.dir = source.readInt();
    snake.movedDir = source.readInt();
    snake.size = source.readInt();
    snakeSize = source.readInt();
    Parcelable[] p = source.readParcelableArray(Point.class.getClassLoader());
    snake.s = new Point[p.length];
    for(int i = 0; i < p.length; ++i)
      snake.s[i] = (Point) p[i];
    fruit.x = source.readInt();
    fruit.y = source.readInt();
    pivotA = source.readParcelable(Point.class.getClassLoader());
    pivotB = source.readParcelable(Point.class.getClassLoader());
    pivotC = source.readParcelable(Point.class.getClassLoader());
    pivotD = source.readParcelable(Point.class.getClassLoader());
  }
}
