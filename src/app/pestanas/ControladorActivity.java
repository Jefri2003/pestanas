package app.pestanas;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.os.Bundle;
import android.view.*;
import android.widget.*;

public class ControladorActivity extends Activity {
    private String tx(int id, Object... datos) { return T.s(this, id, datos); }
    private int i, ranuraPedida, xDisenos;
    private String app; // null = ajustes generales

    private String accion(int r) { return app == null ? Config.accion(this, i, r) : Config.accionEn(this, i, r, app); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        i = getIntent().getIntExtra("i", 0);
        app = getIntent().getStringExtra("app");
        if (b != null) ranuraPedida = b.getInt("ranura");
        pintar();
    }
    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); b.putInt("ranura", ranuraPedida); }

    private void pintar() {
        LinearLayout pag = Ui.pagina(this, (app == null ? "" : Config.nombreApp(this, app) + ": ") + Config.titulo(this, i) + " " + (i / 2 + 1));
        LinearLayout t = Ui.tarjeta(pag);
        for (int r = 0; r < Gesto.RANURAS; r++) {
            final int ranura = r;
            boolean general = app != null && !Config.p(this).contains(Config.claveApp(i, r, app));
            Ui.alTocar(Ui.fila(t, T.de(this, "g_" + r), general ? tx(R.string.igual_x, Config.nombre(this, accion(r))) : Config.nombre(this, accion(r))),
                new View.OnClickListener() { public void onClick(View v) { elegir(ranura); } });
        }
        if (app != null) return; // posición y color son comunes a todas las apps
        disenos(Ui.tarjeta(pag));
        t = Ui.tarjeta(pag);
        Ui.deslizador(t, tx(R.string.posicion), i + "_pos", 5, 95, Config.posicion(this, i), " %");
        Ui.deslizador(t, tx(R.string.altura), i + "_alto", 50, 300, Config.alto(this, i), " dp");
        Ui.deslizador(t, tx(R.string.ancho), i + "_ancho", 8, 40, Config.ancho(this, i), " dp");
        Ui.deslizador(t, tx(R.string.opacidad), i + "_op", 0, 100, Config.opacidad(this, i), " %");
        LinearLayout colores = Ui.caja(this, false);
        colores.setPadding(Ui.dp(this, 12), Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 16));
        for (int n = 0; n < Config.COLORES.length; n++) {
            final int color = Config.COLORES[n];
            android.graphics.drawable.GradientDrawable g = Ui.fondo(this, color, 24);
            if (color == Config.color(this, i)) g.setStroke(Ui.dp(this, 3), Color.WHITE);
            View v = new View(this);
            v.setBackground(g);
            v.setContentDescription(tx(R.string.color_n, n + 1));
            v.setOnClickListener(new View.OnClickListener() {
                public void onClick(View x) { Config.p(ControladorActivity.this).edit().putInt(i + "_color", color).apply(); pintar(); }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(this, 40), 1);
            lp.setMargins(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
            colores.addView(v, lp);
        }
        t.addView(colores);
    }

    private void disenos(LinearLayout t) {
        TextView titulo = Ui.texto(this, tx(R.string.diseno_x, T.de(this, "e_" + Config.estilo(this, i))), 17, Color.WHITE);
        titulo.setPadding(Ui.dp(this, 18), Ui.dp(this, 14), 0, Ui.dp(this, 10));
        t.addView(titulo);
        final HorizontalScrollView h = new HorizontalScrollView(this);
        h.setHorizontalScrollBarEnabled(false);
        LinearLayout f = Ui.caja(this, false);
        f.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), 0);
        for (int n = 0; n < Estilo.TOTAL; n++) {
            final int estilo = n;
            boolean elegido = n == Config.estilo(this, i);
            LinearLayout celda = Ui.caja(this, true);
            celda.setPadding(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
            View m = new Estilo.Muestra(this, n, i % 2 == 1, Config.color(this, i));
            android.graphics.drawable.GradientDrawable g = Ui.fondo(this, 0xFF0B0C0E, 14);
            g.setStroke(Ui.dp(this, elegido ? 3 : 1), elegido ? Color.WHITE : 0xFF44484E);
            m.setBackground(g);
            m.setClipToOutline(true);
            celda.addView(m, new LinearLayout.LayoutParams(Ui.dp(this, 80), Ui.dp(this, 124)));
            TextView nombre = Ui.texto(this, T.de(this, "e_" + n), 13, elegido ? Color.WHITE : Ui.GRIS);
            nombre.setGravity(Gravity.CENTER);
            nombre.setPadding(0, Ui.dp(this, 6), 0, 0);
            celda.addView(nombre, new LinearLayout.LayoutParams(-1, -2));
            celda.setContentDescription(tx(elegido ? R.string.diseno_elegido : R.string.diseno_x, T.de(this, "e_" + n)));
            celda.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                xDisenos = h.getScrollX();
                Config.p(ControladorActivity.this).edit().putInt(i + "_estilo", estilo).apply();
                pintar();
            } });
            f.addView(celda);
        }
        h.addView(f);
        t.addView(h);
        h.post(new Runnable() { public void run() { h.scrollTo(xDisenos, 0); } });
        Ui.alTocar(Ui.fila(t, tx(R.string.usar_todas), tx(R.string.conserva_color)), new View.OnClickListener() {
            public void onClick(View v) {
                SharedPreferences.Editor e = Config.p(ControladorActivity.this).edit();
                for (int k = 0; k < Config.TOTAL; k++) e.putInt(k + "_estilo", Config.estilo(ControladorActivity.this, i));
                e.apply();
                Toast.makeText(ControladorActivity.this, tx(R.string.aplicado), Toast.LENGTH_SHORT).show();
            }
        });
    }
    /** Primero la categoría, luego la acción. */
    private void elegir(final int ranura) {
        final java.util.List<String> ids = new java.util.ArrayList<>(), op = new java.util.ArrayList<>();
        if (app != null) { ids.add("#general"); op.add(tx(R.string.igual)); }
        ids.add("nada"); op.add(tx(R.string.a_nada));
        for (String c : Config.CATEGORIAS) { ids.add("#" + c); op.add(T.de(this, c) + "  ›"); }
        ids.add("#app"); op.add(tx(R.string.abrir_app));
        ids.add("#web"); op.add(tx(R.string.abrir_web));
        ids.add("#tel"); op.add(tx(R.string.llamar_num));
        if (ranura == Gesto.PULSADO) for (String[] x : Config.ACCIONES) if (x[0].startsWith("desliz_")) { ids.add(x[0]); op.add(T.de(this, "a_" + x[0])); }
        new AlertDialog.Builder(this).setTitle(T.de(this, "g_" + ranura)).setItems(op.toArray(new String[0]), new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int k) {
                String id = ids.get(k);
                if (!id.startsWith("#")) guardar(ranura, id);
                else if (id.equals("#general")) guardar(ranura, null);
                else if (id.equals("#web") || id.equals("#tel")) escribir(ranura, id.equals("#web"));
                else if (id.equals("#app")) {
                    ranuraPedida = ranura;
                    startActivityForResult(new Intent(ControladorActivity.this, AppsActivity.class), 1);
                } else elegirDe(ranura, id.substring(1));
            }
        }).setNegativeButton(tx(R.string.cancelar), null).show();
    }
    private void elegirDe(final int ranura, String categoria) {
        final java.util.List<String> ids = new java.util.ArrayList<>(), nombres = new java.util.ArrayList<>();
        for (String[] a : Config.ACCIONES) if (a[1].equals(categoria)) { ids.add(a[0]); nombres.add(T.de(this, "a_" + a[0])); }
        new AlertDialog.Builder(this).setTitle(T.de(this, categoria)).setSingleChoiceItems(nombres.toArray(new String[0]),
            ids.indexOf(accion(ranura)), new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int k) { d.dismiss(); guardar(ranura, ids.get(k)); }
            }).setNegativeButton(tx(R.string.volver), new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int k) { elegir(ranura); }
            }).show();
    }
    private void escribir(final int ranura, final boolean web) {
        final EditText e = new EditText(this);
        e.setHint(web ? tx(R.string.ejemplo) : tx(R.string.telefono));
        e.setSingleLine();
        e.setInputType(web ? android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI
            : android.text.InputType.TYPE_CLASS_PHONE);
        String actual = accion(ranura);
        if (actual.startsWith(web ? "web:" : "tel:")) e.setText(actual.substring(4));
        FrameLayout f = new FrameLayout(this);
        f.setPadding(Ui.dp(this, 20), Ui.dp(this, 8), Ui.dp(this, 20), 0);
        f.addView(e);
        new AlertDialog.Builder(this).setTitle(web ? tx(R.string.titulo_web) : tx(R.string.titulo_tel)).setView(f)
            .setNegativeButton(tx(R.string.cancelar), null).setPositiveButton(tx(R.string.guardar), new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int k) {
                    String t = e.getText().toString().trim();
                    if (t.isEmpty()) return;
                    if (web && !t.matches("(?i)https?://.*")) t = "https://" + t;
                    guardar(ranura, (web ? "web:" : "tel:") + t);
                }
            }).show();
    }
    private void guardar(int ranura, String accion) {
        String clave = app == null ? i + "_a" + ranura : Config.claveApp(i, ranura, app);
        if (accion == null) Config.p(this).edit().remove(clave).apply();
        else Config.p(this).edit().putString(clave, accion).apply();
        pintar();
    }
    @Override protected void onActivityResult(int q, int r, Intent d) {
        if (r == RESULT_OK && d != null) guardar(ranuraPedida, "app:" + d.getStringExtra("paquete"));
    }
}
