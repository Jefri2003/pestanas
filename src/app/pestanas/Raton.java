package app.pestanas;

import android.accessibilityservice.GestureDescription;
import android.graphics.*;
import android.view.*;
import android.widget.*;

/** Panel táctil pequeño que mueve una flecha y toca donde ella apunta. */
final class Raton {
    private String tx(int id, Object... datos) { return T.s(s, id, datos); }
    private final PestanasService s;
    private final WindowManager wm;
    private View flecha;
    private LinearLayout panel;
    private WindowManager.LayoutParams pf, pp;
    float x, y;

    Raton(PestanasService s, WindowManager wm) { this.s = s; this.wm = wm; }
    boolean abierto() { return panel != null; }

    void cerrar() {
        if (panel == null) return;
        wm.removeViewImmediate(panel); wm.removeViewImmediate(flecha);
        panel = null; flecha = null;
    }
    void ver(boolean si) {
        if (panel == null) return;
        panel.setVisibility(si ? View.VISIBLE : View.GONE); flecha.setVisibility(si ? View.VISIBLE : View.GONE);
    }

    void abrir(boolean derecha) {
        if (panel != null) return;
        Point sc = s.pantalla();
        x = sc.x / 2f; y = sc.y / 3f;
        pp = PestanasService.ventana(-2, -2, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL);
        int ancho = Ui.dp(s, 208), alto = Ui.dp(s, 260), margen = Ui.dp(s, 28);
        pp.x = derecha ? sc.x - ancho - margen : margen;
        pp.y = Math.max(0, sc.y - alto - Ui.dp(s, 72));

        panel = Ui.caja(s, true);
        panel.setBackground(Ui.panel(s, 28));
        panel.setPadding(Ui.dp(s, 6), Ui.dp(s, 4), Ui.dp(s, 6), Ui.dp(s, 6));
        LinearLayout arriba = Ui.caja(s, false);
        TextView asa = Ui.texto(s, "≡  " + tx(R.string.f_raton), 15, Color.WHITE);
        asa.setGravity(Gravity.CENTER_VERTICAL);
        asa.setPadding(Ui.dp(s, 12), 0, 0, 0);
        asa.setContentDescription(tx(R.string.raton_mover));
        asa.setOnTouchListener(new View.OnTouchListener() {
            float x0, y0; int px, py;
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { x0 = e.getRawX(); y0 = e.getRawY(); px = pp.x; py = pp.y; }
                else if (e.getActionMasked() == MotionEvent.ACTION_MOVE && panel != null) {
                    Point t = s.pantalla();
                    pp.x = Math.max(0, Math.min(t.x - panel.getWidth(), px + (int) (e.getRawX() - x0)));
                    pp.y = Math.max(0, Math.min(t.y - panel.getHeight(), py + (int) (e.getRawY() - y0)));
                    wm.updateViewLayout(panel, pp);
                }
                return true;
            }
        });
        arriba.addView(asa, new LinearLayout.LayoutParams(0, Ui.dp(s, 44), 1));
        arriba.addView(boton(R.drawable.i_cerrar, tx(R.string.raton_cerrar), new Runnable() { public void run() { cerrar(); } }),
            new LinearLayout.LayoutParams(Ui.dp(s, 52), Ui.dp(s, 44)));
        panel.addView(arriba);
        panel.addView(new Zona(), new LinearLayout.LayoutParams(Ui.dp(s, 196), Ui.dp(s, 150)));
        LinearLayout abajo = Ui.caja(s, false);
        View[] bs = {
            boton(R.drawable.i_atras, tx(R.string.b_atras), new Runnable() { public void run() { s.ejecutar("atras"); } }),
            boton(R.drawable.i_subir, tx(R.string.subir), new Runnable() { public void run() { recorrer(true); } }),
            boton(R.drawable.i_bajar, tx(R.string.bajar), new Runnable() { public void run() { recorrer(false); } })};
        for (View b : bs) abajo.addView(b, new LinearLayout.LayoutParams(0, Ui.dp(s, 48), 1));
        panel.addView(abajo, new LinearLayout.LayoutParams(Ui.dp(s, 196), -2));

        pf = PestanasService.ventana(Ui.dp(s, 26), Ui.dp(s, 34),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
        pf.x = (int) x; pf.y = (int) y;
        flecha = new Flecha();
        wm.addView(panel, pp);
        wm.addView(flecha, pf);
    }
    private View boton(int icono, String descripcion, final Runnable r) {
        View b = Ui.icono(s, icono, Color.WHITE);
        b.setContentDescription(descripcion);
        Ui.pulsable(b, Color.TRANSPARENT, 24);
        b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { s.h.post(r); } });
        return b;
    }

    private void mover(float dx, float dy) {
        if (flecha == null) return;
        Point sc = s.pantalla();
        x = Math.max(0, Math.min(sc.x - 1, x + dx)); y = Math.max(0, Math.min(sc.y - 1, y + dy));
        pf.x = (int) x; pf.y = (int) y;
        wm.updateViewLayout(flecha, pf);
    }
    void tocar(boolean largo) {
        Path p = new Path(); p.moveTo(x, y);
        enviar(p, largo ? 700 : 50);
    }
    private void recorrer(boolean arriba) {
        Point sc = s.pantalla();
        float d = sc.y * .3f, m = sc.y * .12f;
        float y1 = Math.max(m, Math.min(sc.y - m, y)), y2 = Math.max(m / 2, Math.min(sc.y - m / 2, y1 + (arriba ? d : -d)));
        if (Math.abs(y2 - y1) < d) y1 = arriba ? y2 - d : y2 + d; // cerca del borde se empieza más adentro
        Path p = new Path(); p.moveTo(x, y1); p.lineTo(x, y2);
        enviar(p, 220);
    }
    /** Nuestras ventanas dejan pasar el toque simulado mientras dura. */
    private void enviar(final Path p, final int duracion) {
        dejarPasar(true);
        s.h.postDelayed(new Runnable() { public void run() {
            GestureDescription g = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(p, 0, duracion)).build();
            if (!s.dispatchGesture(g, null, null)) s.aviso(tx(R.string.no_permite));
        } }, 60);
        s.h.postDelayed(new Runnable() { public void run() { dejarPasar(false); } }, duracion + 220);
    }
    private void dejarPasar(boolean si) {
        s.pestanasTocables(!si);
        if (panel == null) return;
        if (si) pp.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE; else pp.flags &= ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        wm.updateViewLayout(panel, pp);
    }

    /** Arrastrar mueve, tocar hace clic, mantener y soltar hace clic largo. */
    private final class Zona extends View {
        private float ux, uy, x0, y0;
        private boolean movio, largo;
        private final float vel = Config.p(s).getInt("raton_vel", 22) / 10f;
        private final Runnable mantener = new Runnable() { public void run() {
            largo = true;
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        } };
        Zona() {
            super(s);
            android.graphics.drawable.GradientDrawable g = Ui.fondo(s, 0xFF0E1012, 20);
            g.setStroke(Ui.dp(s, 2), s.colorActual);
            setBackground(g);
            setContentDescription(tx(R.string.raton_panel));
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            float rx = e.getRawX(), ry = e.getRawY();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    ux = x0 = rx; uy = y0 = ry; movio = largo = false;
                    s.h.postDelayed(mantener, 500); break;
                case MotionEvent.ACTION_MOVE:
                    if (!movio && Math.hypot(rx - x0, ry - y0) > Ui.dp(s, 6)) { movio = true; largo = false; s.h.removeCallbacks(mantener); }
                    if (movio) mover((rx - ux) * vel, (ry - uy) * vel);
                    ux = rx; uy = ry; break;
                case MotionEvent.ACTION_UP:
                    s.h.removeCallbacks(mantener);
                    if (!movio) tocar(largo);
                    break;
                case MotionEvent.ACTION_CANCEL: s.h.removeCallbacks(mantener); break;
            }
            return true;
        }
    }
    private final class Flecha extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path f = new Path();
        Flecha() {
            super(s);
            float d = Ui.dp(s, 1);
            f.moveTo(d, d); f.lineTo(d, 25 * d); f.lineTo(7 * d, 19.5f * d); f.lineTo(11 * d, 29 * d);
            f.lineTo(15 * d, 27.3f * d); f.lineTo(11 * d, 18 * d); f.lineTo(19 * d, 18 * d); f.close();
        }
        @Override protected void onDraw(Canvas c) {
            p.setStyle(Paint.Style.FILL); p.setColor(Color.WHITE); c.drawPath(f, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Ui.dp(s, 1.5f)); p.setColor(Color.BLACK); c.drawPath(f, p);
        }
    }
}
