package com.example.snakeclassic;

import android.app.AlertDialog;
import android.app.Dialog;
import android.app.DialogFragment;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

/**
 * Asks a yes/no question. The positive answer is passed to the target fragment
 * or, if there is none, to the activity; it has to implement OnConfirmListener.
 */
public class DialogConfirm extends DialogFragment {
  interface OnConfirmListener {
    void onConfirm();
  }

  private static final String KEY_MESSAGE = "message";

  static DialogConfirm newInstance(int messageId) {
    Bundle b = new Bundle();
    b.putInt(KEY_MESSAGE, messageId);
    DialogConfirm dialog = new DialogConfirm();
    dialog.setArguments(b);
    return dialog;
  }

  @Override
  public Dialog onCreateDialog(Bundle savedInstanceState) {
    View v = getActivity().getLayoutInflater()
        .inflate(R.layout.dialog_quit, null);
    TextView txtMsg = (TextView) v.findViewById(R.id.dialog_msg);
    txtMsg.setText(getArguments().getInt(KEY_MESSAGE));

    v.findViewById(R.id.but_quit_yes).setOnClickListener(
        new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        dismiss();
        Object listener = getTargetFragment() != null
            ? getTargetFragment() : getActivity();
        ((OnConfirmListener) listener).onConfirm();
      }
    });
    v.findViewById(R.id.but_quit_no).setOnClickListener(
        new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        dismiss();
      }
    });
    return new AlertDialog.Builder(getActivity()).setView(v).create();
  }

  @Override
  public void onStart() {
    getDialog().setCanceledOnTouchOutside(false);
    super.onStart();
  }
}
