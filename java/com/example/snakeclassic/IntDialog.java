package com.example.snakeclassic;

/**
 * Interface for DialogState and ActSnakeGame connection. It provides the general
 * method startNewGame() that is invoked when a player wants to start a new game
 * after he loses or wins.
 * Created by Maxim on 27.04.2015.
 */
interface IntDialog {
  public void startNewGame();
  public final String KEY_TITLE = "dialogTitle";
}
