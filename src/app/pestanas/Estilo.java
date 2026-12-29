package app.pestanas;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Los dibujos posibles de una pestaña. La zona táctil es siempre el rectángulo completo. */
final class Estilo {
    static final String[] NOMBRES = {"Onda", "Píldora", "Media luna", "Neón", "Puntos", "Cristal", "Flecha", "Clásica"};
    private static final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Path f = new Path();

    private static int mezcla(int c, int con, float t) {
        return Color.rgb(Math.round(Color.red(c) + (Color.red(con) - Color.red(c)) * t),
            Math.round(Color.green(c) + (Color.green(con) - Color.green(c)) * t),
            Math.round(Color.blue(c) + (Color.blue(con) - Color.blue(c)) * t));
    }
    private static int alfa(int c, int a) { return c & 0xFFFFFF | a << 24; }
    private static void relleno(int c) { p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(c); }
    private static void trazo(int c, float ancho) {
        p.setShader(null); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(ancho); p.setColor(c);
        p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
    }

    /** Solo desde el hilo principal. Se dibuja como pestaña izquierda; la derecha es su reflejo. */
    static void dibujar(Canvas c, int estilo, RectF z, boolean derecha, int color, int alfa, float d) {
        if (alfa <= 0) return;
        int capa = c.saveLayerAlpha(z.left - 6 * d, z.top - 2 * d, z.right + 6 * d, z.bottom + 2 * d, alfa);
        if (derecha) { c.translate(z.right, z.top); c.scale(-1, 1); } else c.translate(z.left, z.top);
        float w = z.width(), h = z.height();
        int claro = mezcla(color, Color.WHITE, .45f), oscuro = mezcla(color, Color.BLACK, .25f);
        f.reset();
        switch (estilo) {
            case 1: { // Píldora: cápsula separada del borde
                float g = Math.min(w * .5f, 10 * d), x = (w - g) / 2;
                relleno(color);
                p.setShader(new LinearGradient(0, 0, 0, h, new int[]{claro, color, oscuro}, null, Shader.TileMode.CLAMP));
                c.drawRoundRect(x, d, x + g, h - d, g / 2, g / 2, p);
                relleno(0x66FFFFFF);
                c.drawRoundRect(x + g * .22f, g * .6f, x + g * .42f, h * .45f, g, g, p);
                break;
            }
            case 2: { // Media luna
                f.addArc(new RectF(-w + d, d, w - d, h - d), -90, 180);
                f.close();
                relleno(color);
                p.setShader(new RadialGradient(0, h / 2, h / 2, new int[]{claro, color, oscuro}, null, Shader.TileMode.CLAMP));
                c.drawPath(f, p);
                f.reset(); f.addArc(new RectF(-w + d, d, w - d, h - d), -75, 150);
                trazo(0x99FFFFFF, 1.3f * d); c.drawPath(f, p);
                break;
            }
            case 3: { // Neón: línea brillante con resplandor
                float x = w / 2;
                float[] anchos = {w * .95f, w * .62f, w * .36f};
                int[] a = {38, 75, 150};
                for (int k = 0; k < 3; k++) { trazo(alfa(color, a[k]), anchos[k]); c.drawLine(x, w * .5f, x, h - w * .5f, p); }
                trazo(mezcla(color, Color.WHITE, .75f), Math.max(1.8f * d, w * .14f)); c.drawLine(x, w * .5f, x, h - w * .5f, p);
                break;
            }
            case 4: { // Puntos: más grandes hacia el centro
                float max = Math.min(w * .36f, h * .08f);
                for (int k = -3; k <= 3; k++) {
                    float r = max * (1 - Math.abs(k) * .2f), y = h / 2 + k * h * .14f;
                    relleno(k == 0 ? claro : color); c.drawCircle(w / 2, y, r, p);
                    relleno(0x80FFFFFF); c.drawCircle(w / 2 - r * .28f, y - r * .28f, r * .28f, p);
                }
                break;
            }
            case 5: { // Cristal: translúcido con borde y reflejo
                float r = Math.min(w * .7f, 12 * d);
                f.addRoundRect(new RectF(-r, d, w - d, h - d), r, r, Path.Direction.CW);
                relleno(alfa(color, 120)); c.drawPath(f, p);
                p.setShader(new LinearGradient(0, 0, w, h * .6f, new int[]{0xB0FFFFFF, 0x20FFFFFF, 0}, null, Shader.TileMode.CLAMP));
                c.drawPath(f, p);
                trazo(claro, 1.5f * d); c.drawPath(f, p);
                break;
            }
            case 6: { // Flecha: señala hacia dentro
                float m = Math.min(h * .3f, 34 * d), g = Math.min(w * .26f, 5 * d);
                for (int k = 0; k < 2; k++) {
                    f.reset();
                    f.moveTo(w * .2f, h / 2 - m); f.lineTo(w * .75f, h / 2); f.lineTo(w * .2f, h / 2 + m);
                    if (k == 0) trazo(alfa(oscuro, 200), g + 2 * d); else trazo(claro, g);
                    c.drawPath(f, p);
                }
                relleno(color);
                c.drawCircle(w * .28f, h * .1f, g * .55f, p); c.drawCircle(w * .28f, h * .9f, g * .55f, p);
                break;
            }
            case 7: { // Clásica
                float r = Math.min(w, 10 * d);
                f.addRoundRect(new RectF(-r, 0, w, h), r, r, Path.Direction.CW);
                relleno(color); c.drawPath(f, p);
                break;
            }
            default: { // Onda: el borde de la pantalla se abomba
                float x = w - d;
                f.moveTo(0, 0);
                f.cubicTo(0, h * .2f, x, h * .22f, x, h * .5f);
                f.cubicTo(x, h * .78f, 0, h * .8f, 0, h);
                f.close();
                relleno(color);
                p.setShader(new LinearGradient(0, 0, 0, h, new int[]{oscuro, claro, oscuro}, null, Shader.TileMode.CLAMP));
                c.drawPath(f, p);
                f.reset(); f.moveTo(0, 0); f.cubicTo(0, h * .2f, x, h * .22f, x, h * .5f); f.cubicTo(x, h * .78f, 0, h * .8f, 0, h);
                trazo(0xA0FFFFFF, 1.3f * d); c.drawPath(f, p);
                float q = Math.min(w * .2f, 5 * d);
                f.reset(); f.moveTo(w * .36f, h / 2 - q * 1.6f); f.lineTo(w * .36f + q, h / 2); f.lineTo(w * .36f, h / 2 + q * 1.6f);
                trazo(Color.WHITE, 1.8f * d); c.drawPath(f, p);
            }
        }
        p.setShader(null);
        c.restoreToCount(capa);
    }

    /** Vista previa sobre una esquina de pantalla simulada. */
    static final class Muestra extends View {
        private final int estilo, color;
        private final boolean derecha;
        Muestra(Context c, int estilo, boolean derecha, int color) { super(c); this.estilo = estilo; this.derecha = derecha; this.color = color; }
        @Override protected void onDraw(Canvas c) {
            float d = getResources().getDisplayMetrics().density, w = 24 * d, m = 12 * d;
            RectF z = derecha ? new RectF(getWidth() - w, m, getWidth(), getHeight() - m) : new RectF(0, m, w, getHeight() - m);
            dibujar(c, estilo, z, derecha, color, 255, d);
        }
    }
    private Estilo() {}
}
