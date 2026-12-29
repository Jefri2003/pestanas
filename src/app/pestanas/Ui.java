package app.pestanas;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.*;
import android.content.res.ColorStateList;
import android.view.*;
import android.widget.*;

/** Piezas de interfaz compartidas. */
final class Ui {
    static final int TARJETA = 0xFF1E2023, AZUL = 0xFF7DB0FF, GRIS = 0xFFB4B8BE;

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static GradientDrawable fondo(Context c, int color, float radio) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color); g.setCornerRadius(dp(c, radio));
        return g;
    }
    /** Superficie de los paneles flotantes: degradado suave y borde fino. */
    static GradientDrawable panel(Context c, float radio) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xF82A2E35, 0xF815171A});
        g.setCornerRadius(dp(c, radio));
        g.setStroke(Math.max(1, dp(c, 1)), 0x2EFFFFFF);
        return g;
    }
    /** Blanco o negro, lo que se lea mejor encima de ese color. */
    static int encima(int color) { return Color.luminance(color) > .32f ? 0xFF101214 : Color.WHITE; }
    static ImageView icono(Context c, int recurso, int color) {
        ImageView v = new ImageView(c);
        v.setImageResource(recurso);
        v.setColorFilter(color);
        v.setScaleType(ImageView.ScaleType.CENTER);
        return v;
    }
    static void pulsable(View v, int color, float radio) {
        Context c = v.getContext();
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), fondo(c, color, radio), fondo(c, Color.WHITE, radio)));
    }
    static TextView texto(Context c, String s, float sp, int color) {
        TextView t = new TextView(c);
        t.setText(s); t.setTextSize(sp); t.setTextColor(color);
        return t;
    }
    static LinearLayout caja(Context c, boolean vertical) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(vertical ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        return l;
    }
    static LinearLayout pagina(android.app.Activity a, String titulo) {
        // Al repintar se conserva el punto donde estaba la página.
        View previa = ((ViewGroup) a.findViewById(android.R.id.content)).getChildAt(0);
        final int y = previa == null ? 0 : previa.getScrollY();
        final ScrollView s = new ScrollView(a);
        LinearLayout l = caja(a, true);
        l.setPadding(dp(a, 14), dp(a, 20), dp(a, 14), dp(a, 32));
        TextView t = texto(a, titulo, 26, Color.WHITE);
        t.setPadding(dp(a, 12), 0, 0, dp(a, 14));
        l.addView(t);
        s.addView(l);
        a.setContentView(s);
        if (y > 0) s.post(new Runnable() { public void run() { s.scrollTo(0, y); } });
        return l;
    }
    static LinearLayout tarjeta(LinearLayout pagina) {
        Context c = pagina.getContext();
        LinearLayout l = caja(c, true);
        l.setBackground(fondo(c, TARJETA, 22));
        l.setClipToOutline(true);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(c, 14);
        pagina.addView(l, p);
        return l;
    }
    /** Fila con título y detalle; devuelve la fila horizontal para añadirle controles. */
    static LinearLayout fila(LinearLayout tarjeta, String titulo, String detalle) {
        Context c = tarjeta.getContext();
        LinearLayout f = caja(c, false);
        f.setGravity(Gravity.CENTER_VERTICAL);
        f.setMinimumHeight(dp(c, 60));
        f.setPadding(dp(c, 18), dp(c, 12), dp(c, 16), dp(c, 12));
        LinearLayout t = caja(c, true);
        t.addView(texto(c, titulo, 17, Color.WHITE));
        if (detalle != null) t.addView(texto(c, detalle, 14, AZUL));
        f.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        tarjeta.addView(f);
        return f;
    }
    static void alTocar(LinearLayout fila, View.OnClickListener l) {
        pulsable(fila, Color.TRANSPARENT, 0);
        fila.setOnClickListener(l);
    }
    static Switch interruptor(LinearLayout fila, final String clave, boolean inicial, String descripcion) {
        final Context c = fila.getContext();
        Switch s = new Switch(c);
        s.setChecked(Config.p(c).getBoolean(clave, inicial));
        s.setContentDescription(descripcion);
        s.setMinHeight(dp(c, 48));
        s.setPadding(dp(c, 14), 0, 0, 0);
        s.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean v) { Config.p(c).edit().putBoolean(clave, v).apply(); }
        });
        fila.addView(s);
        return s;
    }
    static void deslizador(LinearLayout tarjeta, final String titulo, final String clave, final int min, int max, int valor, final String unidad) {
        final Context c = tarjeta.getContext();
        LinearLayout l = caja(c, true);
        l.setPadding(dp(c, 18), dp(c, 12), dp(c, 16), dp(c, 12));
        final TextView t = texto(c, titulo + ": " + valor + unidad, 16, Color.WHITE);
        l.addView(t);
        SeekBar b = new SeekBar(c);
        b.setMax(max - min); b.setProgress(valor - min);
        b.setContentDescription(titulo);
        b.setMinimumHeight(dp(c, 44));
        b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int v, boolean usuario) {
                t.setText(titulo + ": " + (v + min) + unidad);
                if (usuario) Config.p(c).edit().putInt(clave, v + min).apply();
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        l.addView(b, new LinearLayout.LayoutParams(-1, -2));
        tarjeta.addView(l);
    }
    private Ui() {}
}
