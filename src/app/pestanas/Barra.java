package app.pestanas;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.widget.SeekBar;

/** Barra gruesa con icono y porcentaje. Hereda el manejo táctil y la accesibilidad de SeekBar. */
final class Barra extends SeekBar {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path borde = new Path();
    private final Drawable icono;
    private final int color;
    private final float d = getResources().getDisplayMetrics().density;

    Barra(Context c, int recurso, int color) {
        super(c);
        this.color = color;
        icono = c.getDrawable(recurso).mutate();
        setThumb(null); setBackground(null); setPadding(0, 0, 0, 0);
        p.setTextSize(14 * getResources().getDisplayMetrics().scaledDensity);
        p.setTypeface(Typeface.DEFAULT_BOLD);
    }
    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), r = h / 2, f = getMax() == 0 ? 0 : getProgress() / (float) getMax();
        float lleno = w * f;
        borde.reset(); borde.addRoundRect(0, 0, w, h, r, r, Path.Direction.CW);
        c.save(); c.clipPath(borde);
        p.setShader(null); p.setColor(0xFF3A3F47); c.drawRect(0, 0, w, h, p);
        p.setShader(new LinearGradient(0, 0, w, 0, color, claro(color), Shader.TileMode.CLAMP));
        c.drawRect(0, 0, lleno, h, p);
        p.setShader(null);
        c.restore();
        int t = Math.round(22 * d), x = Math.round(18 * d), y = Math.round((h - t) / 2);
        icono.setBounds(x, y, x + t, y + t);
        icono.setTint(lleno > x + t / 2f ? Ui.encima(color) : Color.WHITE);
        icono.draw(c);
        String s = Math.round(f * 100) + " %";
        float ancho = p.measureText(s), tx = w - ancho - 18 * d;
        p.setColor(lleno > tx + ancho / 2 ? Ui.encima(claro(color)) : Color.WHITE);
        c.drawText(s, tx, h / 2 - (p.ascent() + p.descent()) / 2, p);
    }
    static int claro(int c) {
        return Color.rgb((Color.red(c) * 3 + 255) / 4, (Color.green(c) * 3 + 255) / 4, (Color.blue(c) * 3 + 255) / 4);
    }
}
