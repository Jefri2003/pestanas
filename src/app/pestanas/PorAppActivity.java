package app.pestanas;

import android.app.*;
import android.content.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;

/** Sin "app" lista las apps con gestos propios; con ella, sus seis controladores. */
public class PorAppActivity extends Activity {
    private String app;
    @Override protected void onCreate(Bundle b) { super.onCreate(b); app = getIntent().getStringExtra("app"); }
    @Override protected void onResume() { super.onResume(); if (app == null) lista(); else detalle(); }

    private void lista() {
        LinearLayout pag = Ui.pagina(this, "Acciones por app");
        LinearLayout t = Ui.tarjeta(pag);
        Ui.alTocar(Ui.fila(t, "Agregar una app", "Sus gestos podrán ser distintos a los de las demás"), new View.OnClickListener() {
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
    private static String cuantos(int n) { return n == 0 ? "Sin cambios" : n == 1 ? "1 gesto propio" : n + " gestos propios"; }
    private void abrir(String pk) { startActivity(new Intent(this, PorAppActivity.class).putExtra("app", pk)); }

    private void detalle() {
        LinearLayout pag = Ui.pagina(this, Config.nombreApp(this, app));
        for (int par = 0; par < 3; par++) {
            LinearLayout t = Ui.tarjeta(pag);
            for (int k = 0; k < 2; k++) {
                final int i = par * 2 + k;
                LinearLayout f = Ui.fila(t, Config.titulo(i), cuantos(Config.cambios(this, app, i)));
                View punto = new View(this);
                punto.setBackground(Ui.fondo(this, Config.color(this, i), 12));
                f.addView(punto, new LinearLayout.LayoutParams(Ui.dp(this, 24), Ui.dp(this, 24)));
                Ui.alTocar(f, new View.OnClickListener() { public void onClick(View v) {
                    startActivity(new Intent(PorAppActivity.this, ControladorActivity.class).putExtra("i", i).putExtra("app", app));
                } });
            }
        }
        LinearLayout t = Ui.tarjeta(pag);
        Ui.alTocar(Ui.fila(t, "Quitar esta app", "Vuelve a usar los gestos de siempre"), new View.OnClickListener() {
            public void onClick(View v) {
                new AlertDialog.Builder(PorAppActivity.this).setTitle("¿Quitar los gestos propios de " + Config.nombreApp(PorAppActivity.this, app) + "?")
                    .setNegativeButton("Cancelar", null).setPositiveButton("Quitar", new DialogInterface.OnClickListener() {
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
