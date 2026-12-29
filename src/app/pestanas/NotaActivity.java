package app.pestanas;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.*;
import android.widget.*;

/** Bloc de una sola nota que se guarda sola al salir. */
public class NotaActivity extends Activity {
    EditText e;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout l = Ui.caja(this, true);
        l.setPadding(Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 12));
        l.addView(Ui.texto(this, "Nota rápida", 19, Color.WHITE));
        e = new EditText(this);
        e.setTextColor(Color.WHITE); e.setTextSize(17);
        e.setGravity(Gravity.TOP); e.setMinLines(5); e.setMaxLines(10);
        e.setHint("Escribe aquí. Se guarda sola al salir");
        e.setText(Config.p(this).getString("nota", ""));
        e.setSelection(e.length());
        l.addView(e, new LinearLayout.LayoutParams(-1, -2));
        TextView listo = Ui.texto(this, "Listo", 16, Ui.AZUL);
        listo.setGravity(Gravity.CENTER); listo.setMinHeight(Ui.dp(this, 48));
        Ui.pulsable(listo, Color.TRANSPARENT, 14);
        listo.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { finish(); } });
        l.addView(listo, new LinearLayout.LayoutParams(-1, -2));
        setContentView(l);
        getWindow().setBackgroundDrawable(new android.graphics.drawable.InsetDrawable(Ui.panel(this, 28), Ui.dp(this, 14)));
        getWindow().setLayout(-1, -2);
        e.requestFocus();
    }
    @Override protected void onPause() {
        super.onPause();
        Config.p(this).edit().putString("nota", e.getText().toString()).apply();
    }
}
