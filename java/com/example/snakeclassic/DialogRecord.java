package com.example.snakeclassic;

import android.app.AlertDialog;
import android.app.Dialog;
import android.app.DialogFragment;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

/**
 * This dialog is shown before DialogState when the result gets into the high
 * scores. It asks for the player's name and can't be left without either
 * saving the result or confirming that it will be lost.
 */
public class DialogRecord extends DialogFragment
                          implements DialogConfirm.OnConfirmListener {
  private static final String KEY_PLACE = "place",
                              KEY_SCORE = "score",
                              KEY_TIME = "time",
                              KEY_DATE = "date";
  private static final int MAX_NAME_LENGTH = 8;

  private EditText editName;
  private TextView txtNote;
  private Button butSave;
  /** the player has been told that their previous record is better */
  private boolean notBest = false;
  private boolean closed = false;

  /** @param title text for the DialogState which is shown afterwards */
  static DialogRecord newInstance(String title, int place, int score,
                                  long time) {
    Bundle b = new Bundle();
    b.putString(IntDialog.KEY_TITLE, title);
    b.putInt(KEY_PLACE, place);
    b.putInt(KEY_SCORE, score);
    b.putLong(KEY_TIME, time);
    b.putLong(KEY_DATE, System.currentTimeMillis());
    DialogRecord dialog = new DialogRecord();
    dialog.setArguments(b);
    return dialog;
  }

  @Override
  public Dialog onCreateDialog(Bundle savedInstanceState) {
    View v = getActivity().getLayoutInflater()
        .inflate(R.layout.dialog_record, null);
    TextView txtResult = (TextView) v.findViewById(R.id.record_result);
    txtResult.setText(getString(R.string.txt_record_result,
        getArguments().getInt(KEY_PLACE), getArguments().getInt(KEY_SCORE)));
    txtNote = (TextView) v.findViewById(R.id.record_note);

    editName = (EditText) v.findViewById(R.id.record_name);
    editName.setFilters(new InputFilter[] {new InputFilter.AllCaps(),
        new InputFilter.LengthFilter(MAX_NAME_LENGTH)});
    editName.addTextChangedListener(new TextWatcher() {
      @Override
      public void beforeTextChanged(CharSequence s, int start, int count,
                                    int after) {}
      @Override
      public void onTextChanged(CharSequence s, int start, int before,
                                int count) {}
      @Override
      public void afterTextChanged(Editable s) {
        // the note was about the previous name
        notBest = false;
        txtNote.setVisibility(View.INVISIBLE);
        butSave.setText(R.string.but_save);
      }
    });
    editName.setOnEditorActionListener(new TextView.OnEditorActionListener() {
      @Override
      public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
        // a hardware Enter key comes twice: when it's pressed and released
        if(event == null || event.getAction() == KeyEvent.ACTION_DOWN)
          save();
        return true;
      }
    });
    butSave = (Button) v.findViewById(R.id.but_record_save);
    butSave.setOnClickListener(new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        save();
      }
    });

    AlertDialog dialog = new AlertDialog(getActivity()) {
      @Override
      public void onBackPressed() {
        DialogConfirm confirm =
            DialogConfirm.newInstance(R.string.txt_lose_score);
        confirm.setTargetFragment(DialogRecord.this, 0);
        confirm.show(getFragmentManager(), "confirm");
      }
    };
    dialog.setView(v);
    return dialog;
  }

  @Override
  public void onStart() {
    getDialog().setCanceledOnTouchOutside(false);
    editName.requestFocus();
    getDialog().getWindow().setSoftInputMode(
        WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
        | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    super.onStart();
  }

  private void save() {
    if(closed) return;
    if(notBest) {
      close();
      return;
    }
    String name = editName.getText().toString().trim();
    if(name.isEmpty()) {
      showNote(getString(R.string.txt_no_name));
      return;
    }
    Bundle b = getArguments();
    HighScores highScores = new HighScores(getActivity());
    HighScores.Record record = new HighScores.Record(name,
        b.getInt(KEY_SCORE), b.getLong(KEY_TIME), b.getLong(KEY_DATE));
    HighScores.Record best = highScores.getUnbeaten(record);
    if(best != null) {
      notBest = true;
      showNote(getString(R.string.txt_not_best, best.score,
          GameThread.formatTime(best.time)));
      butSave.setText(R.string.but_continue);
      return;
    }
    highScores.add(record);
    close();
  }

  private void showNote(String text) {
    txtNote.setText(text);
    txtNote.setVisibility(View.VISIBLE);
  }

  /** The player has agreed to lose the score */
  @Override
  public void onConfirm() {
    close();
  }

  private void close() {
    if(closed) return;
    closed = true;
    dismiss();
    ((IntDialog) getActivity()).showGameState(
        getArguments().getString(IntDialog.KEY_TITLE));
  }
}
