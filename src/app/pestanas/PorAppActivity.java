package app.pestanas;

import android.app.*;
import android.content.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;

/** Sin "app" lista las apps con gestos propios; con ella, sus seis controladores. */
public class PorAppActivity extends Activity {
    private String tx(int id, Object... datos) { return T.s(this, id, datos); }
    private String app;
    @Override protected void onCreate(Bundle b) { super.onCreate(b); app = getIntent().getStringExtra("app"); }
    @Override protected void onResume() { super.onResume(); if (app == null) lista(); else detalle(); }

    private void lista() {
        LinearLayout pag = Ui.pagina(this, tx(R.string.por_app));
        LinearLayout t = Ui.tarjeta(pag);
        Ui.alTocar(Ui.fila(t, tx(R.string.agregar_app), tx(R.string.agregar_app_d)), new View.OnClickListener() {
            public void onClick(View v) { startActivityForResult(new Intent(PorAppActivity.this, AppsActivity.class), 1); }
        });
        java.util.Set<String> apps = Config.apps(this, "apps_propias");
        if (apps.isEmpty()) return;
        t = Ui.tarjeta(pag);
        for (final String pk : apps) {
            int n = Config.cambios(this, pk, -1);
            Ui.alTocar(Ui.fila(t, Config.nombreApp(this, pk), cuantos(n)), new View.OnClickListener() {
                public void onClick(View v) { abrir(pk); }
            });
        }
    }
    private String cuantos(int n) { return n == 0 ? tx(R.string.sin_cambios) : n == 1 ? tx(R.string.un_gesto) : tx(R.string.n_gestos, n); }
    private void abrir(String pk) { startActivity(new Intent(this, PorAppActivity.class).putExtra("app", pk)); }

    private void detalle() {
        LinearLayout pag = Ui.pagina(this, Config.nombreApp(this, app));
        for (int par = 0; par < 3; par++) {
            LinearLayout t = Ui.tarjeta(pag);
            for (int k = 0; k < 2; k++) {
                final int i = par * 2 + k;
                LinearLayout f = Ui.fila(t, Config.titulo(this, i), cuantos(Config.cambios(this, app, i)));
                View punto = new View(this);
                punto.setBackground(Ui.fondo(this, Config.color(this, i), 12));
                f.addView(punto, new LinearLayout.LayoutParams(Ui.dp(this, 24), Ui.dp(this, 24)));
                Ui.alTocar(f, new View.OnClickListener() { public void onClick(View v) {
                    startActivity(new Intent(PorAppActivity.this, ControladorActivity.class).putExtra("i", i).putExtra("app", app));
                } });
            }
        }
        LinearLayout t = Ui.tarjeta(pag);
        Ui.alTocar(Ui.fila(t, tx(R.string.quitar_app), tx(R.string.quitar_app_d)), new View.OnClickListener() {
            public void onClick(View v) {
                new AlertDialog.Builder(PorAppActivity.this).setTitle(tx(R.string.quitar_q, Config.nombreApp(PorAppActivity.this, app)))
                    .setNegativeButton(tx(R.string.cancelar), null).setPositiveButton(tx(R.string.quitar), new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int k) { Config.quitarApp(PorAppActivity.this, app); finish(); }
                    }).show();
            }
        });
    }
    @Override protected void onActivityResult(int q, int r, Intent d) {
        if (r != RESULT_OK || d == null) return;
        String pk = d.getStringExtra("paquete");
        java.util.Set<String> apps = Config.apps(this, "apps_propias");
        apps.add(pk);
        Config.p(this).edit().putStringSet("apps_propias", new java.util.HashSet<>(apps)).apply();
        abrir(pk);
    }
}
