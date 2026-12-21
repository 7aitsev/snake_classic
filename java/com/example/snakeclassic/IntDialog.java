package com.example.snakeclassic;

/**
 * Interface for the connection of ActSnakeGame with DialogState and DialogRecord.
 * startNewGame() is invoked when a player wants to start a new game after they
 * lose or win, showGameState() - when DialogRecord is closed and it's time to
 * show DialogState with the given title.
 * Created by Maxim on 27.04.2015.
 */
interface IntDialog {
  public void startNewGame();
  public void showGameState(String title);
  public final String KEY_TITLE = "dialogTitle";
}
