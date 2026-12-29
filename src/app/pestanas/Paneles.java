package app.pestanas;

import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.media.AudioManager;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

/** Ventanas que se abren encima de la app actual. */
final class Paneles {
    private final PestanasService s;
    private final WindowManager wm;
    private View abierto, flotante;

    Paneles(PestanasService s, WindowManager wm) { this.s = s; this.wm = wm; }

    void cerrar() { if (abierto != null) { View v = abierto; abierto = null; wm.removeViewImmediate(v); } }

    /** Fondo a pantalla completa que se cierra al tocar fuera o con Atrás. */
    private void mostrar(View contenido, FrameLayout.LayoutParams lp, int fondo) {
        cerrar();
        FrameLayout f = new FrameLayout(s) {
            @Override public boolean dispatchKeyEvent(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.KEYCODE_BACK) {
                    if (e.getAction() == KeyEvent.ACTION_UP) cerrar();
                    return true;
                }
                return super.dispatchKeyEvent(e);
            }
        };
        f.setBackgroundColor(fondo);
        f.setFocusableInTouchMode(true);
        f.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { cerrar(); } });
        contenido.setClickable(true);
        f.addView(contenido, lp);
        Point sc = s.pantalla();
        wm.addView(f, PestanasService.ventana(sc.x, sc.y, 0));
        abierto = f;
        f.requestFocus();
    }
    private LinearLayout hoja(String titulo) {
        LinearLayout l = Ui.caja(s, true);
        l.setBackground(Ui.fondo(s, Ui.TARJETA, 26));
        l.setPadding(Ui.dp(s, 16), Ui.dp(s, 18), Ui.dp(s, 16), Ui.dp(s, 16));
        TextView t = Ui.texto(s, titulo, 19, Color.WHITE);
        t.setPadding(Ui.dp(s, 8), 0, 0, Ui.dp(s, 12));
        l.addView(t);
        return l;
    }
    private void mostrarHoja(View l) {
        Point sc = s.pantalla();
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(
            Math.min(sc.x - Ui.dp(s, 28), Ui.dp(s, 420)), -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        p.bottomMargin = Ui.dp(s, 64);
        mostrar(l, p, 0x99000000);
    }
    TextView boton(String texto, View.OnClickListener al) {
        TextView b = Ui.texto(s, texto, 15, Color.WHITE);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(Ui.dp(s, 50));
        b.setPadding(Ui.dp(s, 8), Ui.dp(s, 6), Ui.dp(s, 8), Ui.dp(s, 6));
        Ui.pulsable(b, 0xFF33373C, 16);
        b.setOnClickListener(al);
        return b;
    }
    private LinearLayout filaBotones(LinearLayout l, View... vs) {
        LinearLayout f = Ui.caja(s, false);
        for (View v : vs) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1);
            p.setMargins(Ui.dp(s, 4), Ui.dp(s, 4), Ui.dp(s, 4), Ui.dp(s, 4));
            f.addView(v, p);
        }
        l.addView(f);
        return f;
    }
    private View.OnClickListener accion(final String a) {
        return new View.OnClickListener() { public void onClick(View v) { cerrar(); s.ejecutar(a); } };
    }

    // ---------- apps ----------
    void apps(String titulo, Collection<String> paquetes, boolean editable) {
        LinearLayout l = hoja(titulo);
        PackageManager pm = s.getPackageManager();
        GridLayout g = new GridLayout(s);
        g.setColumnCount(4);
        for (final String pk : paquetes) {
            ApplicationInfo ai;
            try { ai = pm.getApplicationInfo(pk, 0); } catch (PackageManager.NameNotFoundException e) { continue; }
            LinearLayout c = Ui.caja(s, true);
            c.setGravity(Gravity.CENTER_HORIZONTAL);
            c.setPadding(Ui.dp(s, 4), Ui.dp(s, 10), Ui.dp(s, 4), Ui.dp(s, 10));
            ImageView im = new ImageView(s);
            im.setImageDrawable(ai.loadIcon(pm));
            c.addView(im, new LinearLayout.LayoutParams(Ui.dp(s, 48), Ui.dp(s, 48)));
            TextView t = Ui.texto(s, ai.loadLabel(pm).toString(), 12, Color.WHITE);
            t.setMaxLines(1); t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            t.setGravity(Gravity.CENTER);
            c.addView(t);
            Ui.pulsable(c, Color.TRANSPARENT, 14);
            c.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { cerrar(); s.abrirApp(pk); } });
            GridLayout.LayoutParams p = new GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f));
            p.width = 0;
            g.addView(c, p);
        }
        int falta = g.getChildCount() == 0 ? 0 : (4 - g.getChildCount() % 4) % 4;
        for (int k = 0; k < falta; k++) { // mantiene las columnas iguales
            GridLayout.LayoutParams p = new GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f));
            p.width = 0; p.height = 1;
            g.addView(new View(s), p);
        }
        final int maximo = s.pantalla().y * 6 / 10;
        ScrollView sv = new ScrollView(s) {
            @Override protected void onMeasure(int w, int alto) {
                super.onMeasure(w, View.MeasureSpec.makeMeasureSpec(maximo, View.MeasureSpec.AT_MOST));
            }
        };
        sv.addView(g, new FrameLayout.LayoutParams(-1, -2));
        l.addView(sv, new LinearLayout.LayoutParams(-1, -2));
        if (editable) filaBotones(l, boton(paquetes.isEmpty() ? "Elegir apps" : "Cambiar apps", new View.OnClickListener() {
            public void onClick(View v) {
                cerrar();
                s.iniciar(new Intent(s, AppsActivity.class).putExtra("clave", "lanzador"));
            }
        }));
        mostrarHoja(l);
    }

    // ---------- herramientas ----------
    void herramientas() {
        LinearLayout l = hoja("Herramientas rápidas");
        final AudioManager am = (AudioManager) s.getSystemService(Context.AUDIO_SERVICE);
        barra(l, "Volumen multimedia", am.getStreamMaxVolume(AudioManager.STREAM_MUSIC), am.getStreamVolume(AudioManager.STREAM_MUSIC),
            new Cambio() { public void a(int v) { am.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0); } });
        final ContentResolver cr = s.getContentResolver();
        if (Settings.System.canWrite(s)) {
            barra(l, "Brillo", 255, Math.min(255, Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, 128)), new Cambio() {
                public void a(int v) {
                    Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                    Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, Math.max(1, v));
                }
            });
        } else filaBotones(l, boton("Permitir cambiar el brillo", new View.OnClickListener() {
            public void onClick(View v) {
                cerrar();
                s.iniciar(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + s.getPackageName())));
            }
        }));
        filaBotones(l, boton("Anterior", tecla(KeyEvent.KEYCODE_MEDIA_PREVIOUS)),
            boton("Pausa", tecla(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)), boton("Siguiente", tecla(KeyEvent.KEYCODE_MEDIA_NEXT)));
        filaBotones(l, boton("Linterna", accion("linterna")), boton("Captura", accion("captura")), boton("Recorte", accion("seleccion")));
        filaBotones(l, boton("Bloquear", accion("apagar")), boton("Ajustes rápidos", accion("ajustes_rapidos")), boton("Apagado", accion("menu_apagado")));
        filaBotones(l, boton(Config.invisible(s) ? "Mostrar colores" : "Ocultar colores", accion("colores")),
            boton("Giro automático", accion("girar")), boton("Vibración o sonido", accion("vibracion")));
        filaBotones(l, boton("Cámara", accion("camara")), boton("Wi-Fi y datos", accion("internet")),
            boton("Pantalla encendida", accion("despierta")));
        filaBotones(l, boton("Extra oscura", accion("oscuro")), boton("Filtro cálido", accion("calido")),
            boton("Nota rápida", accion("nota")));
        filaBotones(l, boton("Ratón virtual", accion("raton")), boton("Mover pestañas", accion("mover")),
            boton("¿Dónde están?", accion("ubicar")));
        final int maximo = s.pantalla().y - Ui.dp(s, 110);
        ScrollView sv = new ScrollView(s) { // en horizontal no cabe entero
            @Override protected void onMeasure(int w, int alto) {
                super.onMeasure(w, View.MeasureSpec.makeMeasureSpec(maximo, View.MeasureSpec.AT_MOST));
            }
        };
        sv.addView(l);
        mostrarHoja(sv);
    }
    private View.OnClickListener tecla(final int k) {
        return new View.OnClickListener() { public void onClick(View v) { s.musica(k); } };
    }
    private interface Cambio { void a(int v); }
    private void barra(LinearLayout l, String titulo, int max, int valor, final Cambio c) {
        TextView t = Ui.texto(s, titulo, 14, Ui.GRIS);
        t.setPadding(Ui.dp(s, 8), Ui.dp(s, 4), 0, 0);
        l.addView(t);
        SeekBar b = new SeekBar(s);
        b.setMax(max); b.setProgress(valor);
        b.setContentDescription(titulo);
        b.setMinimumHeight(Ui.dp(s, 44));
        b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar x, int v, boolean usuario) {
                if (!usuario) return;
                try { c.a(v); } catch (SecurityException e) { s.aviso("El modo No molestar bloquea este cambio"); }
            }
            public void onStartTrackingTouch(SeekBar x) {}
            public void onStopTrackingTouch(SeekBar x) {}
        });
        l.addView(b, new LinearLayout.LayoutParams(-1, -2));
    }

    // ---------- botones flotantes ----------
    void alternarFlotante() { if (flotante != null) cerrarFlotante(); else abrirFlotante(); }
    void cerrarFlotante() { if (flotante != null) { wm.removeViewImmediate(flotante); flotante = null; } }
    void verFlotante(boolean ver) { if (flotante != null) flotante.setVisibility(ver ? View.VISIBLE : View.GONE); }

    private void abrirFlotante() {
        final Point sc = s.pantalla();
        final WindowManager.LayoutParams p = PestanasService.ventana(-2, -2,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL);
        final int toque = ViewConfiguration.get(s).getScaledTouchSlop();
        // Se arrastra desde cualquier botón.
        final LinearLayout l = new LinearLayout(s) {
            float x0, y0; int px, py; boolean mueve;
            @Override public boolean onInterceptTouchEvent(MotionEvent e) {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    x0 = e.getRawX(); y0 = e.getRawY(); px = p.x; py = p.y; mueve = false;
                } else if (e.getActionMasked() == MotionEvent.ACTION_MOVE
                        && Math.hypot(e.getRawX() - x0, e.getRawY() - y0) > toque) mueve = true;
                return mueve;
            }
            @Override public boolean onTouchEvent(MotionEvent e) {
                if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
                    Point t = s.pantalla();
                    p.x = Math.max(0, Math.min(t.x - getWidth(), px + (int) (e.getRawX() - x0)));
                    p.y = Math.max(0, Math.min(t.y - getHeight(), py + (int) (e.getRawY() - y0)));
                    wm.updateViewLayout(this, p);
                }
                return true;
            }
        };
        l.setBackground(Ui.fondo(s, 0xE01E2023, 28));
        l.setPadding(Ui.dp(s, 6), Ui.dp(s, 4), Ui.dp(s, 6), Ui.dp(s, 4));
        String[][] bs = {{"◀", "Atrás", "atras"}, {"●", "Inicio", "inicio"}, {"■", "Recientes", "recientes"}, {"✕", "Cerrar botones", "flotante"}};
        for (final String[] b : bs) {
            TextView t = Ui.texto(s, b[0], 20, Color.WHITE);
            t.setGravity(Gravity.CENTER);
            t.setContentDescription(b[1]);
            Ui.pulsable(t, Color.TRANSPARENT, 24);
            t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                // Se difiere: cerrar la ventana dentro de su propio toque da problemas.
                s.h.post(new Runnable() { public void run() { s.ejecutar(b[2]); } });
            } });
            l.addView(t, new LinearLayout.LayoutParams(Ui.dp(s, 52), Ui.dp(s, 48)));
        }
        p.x = (sc.x - Ui.dp(s, 220)) / 2;
        p.y = sc.y - Ui.dp(s, 160);
        wm.addView(l, p);
        flotante = l;
    }

    // ---------- recorte ----------
    void recorte(final Bitmap foto) {
        final Recorte r = new Recorte(s, foto);
        FrameLayout f = new FrameLayout(s);
        f.addView(r, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout l = Ui.caja(s, true);
        filaBotones(l, boton("Cancelar", new View.OnClickListener() { public void onClick(View v) { cerrar(); } }),
            boton("Guardar", new View.OnClickListener() { public void onClick(View v) { guardar(r.recortar(), false); } }),
            boton("Compartir", new View.OnClickListener() { public void onClick(View v) { guardar(r.recortar(), true); } }));
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        p.setMargins(Ui.dp(s, 16), 0, Ui.dp(s, 16), Ui.dp(s, 56));
        f.addView(l, p);
        mostrar(f, new FrameLayout.LayoutParams(-1, -1), Color.BLACK);
    }
    private void guardar(final Bitmap b, final boolean compartir) {
        if (b == null) { s.aviso("Arrastra el dedo para marcar una zona"); return; }
        cerrar();
        new Thread(new Runnable() { public void run() {
            final Uri u = escribir(b);
            s.h.post(new Runnable() { public void run() {
                if (u == null) s.aviso("No se pudo guardar el recorte");
                else if (!compartir) s.aviso("Recorte guardado en Imágenes/Pestañas");
                else {
                    Intent i = new Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, u);
                    i.setClipData(ClipData.newRawUri("", u));
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    s.iniciar(Intent.createChooser(i, "Compartir recorte"));
                }
            } });
        } }).start();
    }
    private Uri escribir(Bitmap b) {
        ContentResolver cr = s.getContentResolver();
        ContentValues v = new ContentValues();
        v.put(MediaStore.MediaColumns.DISPLAY_NAME, "Recorte_" + System.currentTimeMillis() + ".png");
        v.put(MediaStore.MediaColumns.MIME_TYPE, "image/png");
        v.put("relative_path", "Pictures/Pestañas");
        Uri u = null;
        try {
            u = cr.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
            if (u == null) return null;
            try (OutputStream o = cr.openOutputStream(u)) {
                if (o == null || !b.compress(Bitmap.CompressFormat.PNG, 100, o)) throw new IOException("png");
            }
            return u;
        } catch (IOException | RuntimeException e) {
            if (u != null) cr.delete(u, null, null);
            return null;
        }
    }

    static final class Recorte extends View {
        private final Bitmap foto;
        private final RectF zona = new RectF();
        private final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
        private float x0, y0;
        Recorte(Context c, Bitmap b) { super(c); foto = b; }
        @Override protected void onDraw(Canvas c) {
            RectF todo = new RectF(0, 0, getWidth(), getHeight());
            c.drawBitmap(foto, null, todo, p);
            c.drawColor(0x90000000);
            if (zona.isEmpty()) {
                p.setColor(Color.WHITE); p.setStyle(Paint.Style.FILL);
                p.setTextAlign(Paint.Align.CENTER); p.setTextSize(Ui.dp(getContext(), 18));
                c.drawText("Arrastra para marcar la zona", getWidth() / 2f, getHeight() / 2f, p);
                return;
            }
            c.save(); c.clipRect(zona); c.drawBitmap(foto, null, todo, p); c.restore();
            p.setColor(Color.WHITE); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Ui.dp(getContext(), 2));
            c.drawRect(zona, p);
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { x0 = e.getX(); y0 = e.getY(); }
            float x = Math.max(0, Math.min(getWidth(), e.getX())), y = Math.max(0, Math.min(getHeight(), e.getY()));
            zona.set(Math.min(x0, x), Math.min(y0, y), Math.max(x0, x), Math.max(y0, y));
            invalidate();
            return true;
        }
        Bitmap recortar() {
            float kx = foto.getWidth() / (float) getWidth(), ky = foto.getHeight() / (float) getHeight();
            int l = (int) (zona.left * kx), t = (int) (zona.top * ky);
            int w = Math.min(foto.getWidth() - l, (int) (zona.width() * kx)), h = Math.min(foto.getHeight() - t, (int) (zona.height() * ky));
            return w < 8 || h < 8 ? null : Bitmap.createBitmap(foto, l, t, w, h);
        }
    }
}
