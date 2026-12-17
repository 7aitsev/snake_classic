package com.example.snakeclassic;

import android.app.AlertDialog;
import android.app.Dialog;
import android.app.DialogFragment;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

/**
 * This dialog is shown when a gamer wins or loses
 * Created by Maxim on 27.04.2015.
 */
public class DialogState extends DialogFragment {
  private boolean closeActivity = true;

  @Override
  public Dialog onCreateDialog(Bundle savedInstanceState) {
    AlertDialog.Builder builder =
        new AlertDialog.Builder(getActivity());
    LayoutInflater inflater = getActivity().getLayoutInflater();
    View v = inflater.inflate(R.layout.dialog_game_state, null);

    builder.setView(v);

    TextView txtMsg = (TextView) v.findViewById(R.id.dialog_msg);
    txtMsg.setText(getArguments().getString(IntDialog.KEY_TITLE));
    Button but_g_over = (Button) v.findViewById(R.id.but_game_over);
    but_g_over.setOnClickListener(new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        ((IntDialog) getActivity()).startNewGame();
        closeActivity = false;
        dismiss();
      }
    });
    return builder.create();
  }

  @Override
  public void onStart() {
    getDialog().setCanceledOnTouchOutside(false);
    super.onStart();
  }

  @Override
  public void onCancel(DialogInterface dialog) {
    if(closeActivity)
      getActivity().finish();
    super.onCancel(dialog);
  }
}
