package app.pestanas;

import android.animation.*;
import android.content.Context;
import android.graphics.*;
import android.text.*;
import android.view.View;
import java.util.*;

/** Capa que no recibe toques: la onda que sigue al dedo y el destello que señala las pestañas. */
final class Animacion extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Path onda = new Path();
    private final int[] origen = new int[2];
    private final float d;
    private boolean siguiendo, derecha, activo, largo, exito;
    private int color;
    private float y0, x, y;
    private float pulso = 1, salida; // salida: 0 = en uso, 1 = terminada
    private String etiqueta;
    private Animator anPulso, anSalida;
    private final List<RectF> zonas = new ArrayList<>();
    private final List<Integer> colores = new ArrayList<>(), estilos = new ArrayList<>();
    private float faro = -1;

    Animacion(Context c) {
        super(c);
        d = getResources().getDisplayMetrics().density;
        tp.setTextSize(17 * getResources().getDisplayMetrics().scaledDensity);
        tp.setTypeface(Typeface.DEFAULT_BOLD);
        tp.setColor(Color.WHITE);
        setVisibility(GONE);
    }

    void empezar(boolean derecha, float x, float y, int color) {
        parar();
        this.derecha = derecha; this.color = color;
        this.x = x; this.y = y0 = y;
        siguiendo = true; activo = largo = false; etiqueta = null; pulso = 1; salida = 0;
        setVisibility(VISIBLE); invalidate();
    }
    void dedo(float x, float y, boolean activo, boolean largo) {
        if (!siguiendo) return;
        this.x = x; this.y = y;
        if (activo && (!this.activo || largo != this.largo)) latido();
        this.activo = activo; this.largo = largo;
        invalidate();
    }
    void etiqueta(String s) {
        if (!siguiendo) return;
        if (s != null && etiqueta != null && !s.equals(etiqueta) && !s.endsWith("%")) latido();
        etiqueta = s; invalidate();
    }
    private void latido() {
        if (anPulso != null) anPulso.cancel();
        ValueAnimator a = ValueAnimator.ofFloat(1, 1.45f, 1).setDuration(220);
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator v) { pulso = (Float) v.getAnimatedValue(); invalidate(); }
        });
        anPulso = a; a.start();
    }
    /** Con éxito estalla un aro; sin él la onda vuelve al borde. */
    void soltar(boolean exito) {
        if (!siguiendo) return;
        siguiendo = false; this.exito = exito;
        ValueAnimator a = ValueAnimator.ofFloat(0, 1).setDuration(exito ? 380 : 200);
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator v) { salida = (Float) v.getAnimatedValue(); invalidate(); }
        });
        terminar(a); anSalida = a; a.start();
    }
    private void terminar(Animator a) {
        a.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator x) { if (!siguiendo && anSalida == x) { anSalida = null; faro = -1; setVisibility(GONE); } }
        });
    }
    /** Ilumina todas las pestañas tres veces. */
    void ubicar(List<RectF> zonas, List<Integer> colores, List<Integer> estilos) {
        parar();
        siguiendo = false; salida = 1;
        this.zonas.clear(); this.zonas.addAll(zonas);
        this.colores.clear(); this.colores.addAll(colores);
        this.estilos.clear(); this.estilos.addAll(estilos);
        setVisibility(VISIBLE);
        ValueAnimator a = ValueAnimator.ofFloat(0, 3).setDuration(2400);
        a.setInterpolator(new android.view.animation.LinearInterpolator());
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator v) { faro = (Float) v.getAnimatedValue(); invalidate(); }
        });
        terminar(a); anSalida = a; a.start();
    }
    private void parar() {
        Animator a = anSalida;
        anSalida = null; // así su final no oculta la animación nueva
        if (a != null) a.cancel();
        if (anPulso != null) { anPulso.cancel(); anPulso = null; }
        faro = -1;
    }
    void ocultar() { parar(); siguiendo = false; setVisibility(GONE); }

    private static int alfa(int c, float a) { return (c & 0xFFFFFF) | Math.round(255 * Math.max(0, Math.min(1, a))) << 24; }

    @Override protected void onDraw(Canvas c) {
        getLocationOnScreen(origen);
        c.translate(-origen[0], -origen[1]);
        if (faro >= 0) { dibujarFaro(c); return; }
        if (salida >= 1) return;
        float borde = derecha ? origen[0] + getWidth() : origen[0], s = derecha ? -1 : 1;
        float queda = 1 - salida;
        float avance = Math.max(26 * d, Math.min(130 * d, (x - borde) * s)) * (exito && salida > 0 ? queda * queda : queda);
        float px = borde + s * avance, medio = 74 * d;
        // Si el dedo sube o baja mucho, la onda va con él.
        float base = Math.max(y - 60 * d, Math.min(y + 60 * d, y0));

        onda.reset();
        onda.moveTo(borde, base - medio);
        onda.cubicTo(borde, base - medio * .45f, px, y - 30 * d, px, y);
        onda.cubicTo(px, y + 30 * d, borde, base + medio * .45f, borde, base + medio);
        onda.close();
        p.setStyle(Paint.Style.FILL); p.setColor(alfa(color, (activo ? .85f : .5f) * queda));
        c.drawPath(onda, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.5f * d); p.setColor(alfa(Color.WHITE, (activo ? .9f : .45f) * queda));
        c.drawPath(onda, p);

        float r = (activo ? 19 : 11) * d * pulso;
        p.setStyle(Paint.Style.FILL); p.setColor(alfa(Color.WHITE, .95f * queda)); c.drawCircle(px, y, r, p);
        p.setColor(alfa(color, queda)); c.drawCircle(px, y, r * .72f, p);
        if (largo) { // segundo aro: recorrido largo
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3 * d); p.setColor(alfa(Color.WHITE, .9f * queda));
            c.drawCircle(px, y, r + 8 * d, p);
        }
        if (salida > 0 && exito) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(6 * d * queda); p.setColor(alfa(color, queda));
            c.drawCircle(x, y, (20 + 70 * salida) * d, p);
            p.setStrokeWidth(2.5f * d * queda); p.setColor(alfa(Color.WHITE, queda));
            c.drawCircle(x, y, (14 + 52 * salida) * d, p);
        }
        if (etiqueta != null && queda > 0) dibujarEtiqueta(c, borde, s, queda);
    }
    /** Por encima del dedo, para que el pulgar no la tape. */
    private void dibujarEtiqueta(Canvas c, float borde, float s, float queda) {
        CharSequence t = TextUtils.ellipsize(etiqueta, tp, getWidth() - 72 * d, TextUtils.TruncateAt.END);
        float ancho = tp.measureText(t, 0, t.length()) + 32 * d, alto = 44 * d;
        float izq = derecha ? borde - 20 * d - ancho : borde + 20 * d;
        float arriba = y - 122 * d;
        if (arriba < origen[1] + 36 * d) arriba = y + 78 * d;
        p.setStyle(Paint.Style.FILL); p.setColor(alfa(0x1E2023, .96f * queda));
        c.drawRoundRect(izq, arriba, izq + ancho, arriba + alto, alto / 2, alto / 2, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.5f * d); p.setColor(alfa(color, queda));
        c.drawRoundRect(izq, arriba, izq + ancho, arriba + alto, alto / 2, alto / 2, p);
        tp.setAlpha(Math.round(255 * queda));
        c.drawText(t, 0, t.length(), izq + 16 * d, arriba + alto / 2 - (tp.ascent() + tp.descent()) / 2, tp);
    }
    private void dibujarFaro(Canvas c) {
        float f = faro % 1, brillo = (float) Math.sin(Math.PI * f);
        for (int k = 0; k < zonas.size(); k++) {
            RectF z = zonas.get(k);
            float e = 34 * d * f;
            p.setStyle(Paint.Style.FILL); p.setColor(alfa(colores.get(k), .35f * brillo));
            float cx = z.centerX(), rx = z.width() + e; // halo ovalado que crece desde el borde
            c.drawOval(cx - rx, z.top - e / 2, cx + rx, z.bottom + e / 2, p);
            Estilo.dibujar(c, estilos.get(k), z, z.left > origen[0] + getWidth() / 2f, colores.get(k), Math.round(255 * (.5f + .5f * brillo)), d);
        }
    }
}
