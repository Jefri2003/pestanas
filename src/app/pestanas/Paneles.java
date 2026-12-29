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
        contenido.setTranslationY(Ui.dp(s, 48)); contenido.setAlpha(0);
        contenido.animate().translationY(0).alpha(1).setDuration(200)
            .setInterpolator(new android.view.animation.DecelerateInterpolator());
    }
    private LinearLayout hoja(String titulo, View... extra) {
        LinearLayout l = Ui.caja(s, true);
        l.setBackground(Ui.panel(s, 32));
        l.setPadding(Ui.dp(s, 14), Ui.dp(s, 10), Ui.dp(s, 14), Ui.dp(s, 16));
        View asa = new View(s);
        asa.setBackground(Ui.fondo(s, 0x55FFFFFF, 2));
        LinearLayout.LayoutParams pa = new LinearLayout.LayoutParams(Ui.dp(s, 36), Ui.dp(s, 4));
        pa.gravity = Gravity.CENTER_HORIZONTAL;
        l.addView(asa, pa);
        LinearLayout f = Ui.caja(s, false);
        f.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = Ui.texto(s, titulo, 20, Color.WHITE);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(Ui.dp(s, 8), 0, 0, 0);
        f.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        for (View v : extra) f.addView(v, new LinearLayout.LayoutParams(Ui.dp(s, 44), Ui.dp(s, 44)));
        l.addView(f, new LinearLayout.LayoutParams(-1, Ui.dp(s, 52)));
        return l;
    }
    /** Botón redondo solo con icono. */
    View redondo(int icono, String descripcion, int fondo, View.OnClickListener al) {
        ImageView v = Ui.icono(s, icono, Color.WHITE);
        v.setContentDescription(descripcion);
        Ui.pulsable(v, fondo, 40);
        v.setOnClickListener(al);
        return v;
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
        Ui.pulsable(b, 0xFF3A3F47, 25);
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
            c.addView(im, new LinearLayout.LayoutParams(Ui.dp(s, 54), Ui.dp(s, 54)));
            TextView t = Ui.texto(s, ai.loadLabel(pm).toString(), 12, Color.WHITE);
            t.setMaxLines(1); t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Ui.dp(s, 6), 0, 0);
            c.addView(t);
            Ui.pulsable(c, Color.TRANSPARENT, 20);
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
    private static final Object[][] FICHAS = {
        {"linterna", R.drawable.i_linterna, "Linterna"}, {"internet", R.drawable.i_wifi, "Wi-Fi y datos"},
        {"bluetooth", R.drawable.i_bluetooth, "Bluetooth"}, {"girar", R.drawable.i_girar, "Giro"},
        {"vibracion", R.drawable.i_vibrar, "Vibración"}, {"despierta", R.drawable.i_despierta, "No apagar"},
        {"oscuro", R.drawable.i_luna, "Extra oscura"}, {"calido", R.drawable.i_libro, "Filtro cálido"},
        {"captura", R.drawable.i_captura, "Captura"}, {"seleccion", R.drawable.i_recorte, "Recorte"},
        {"camara", R.drawable.i_camara, "Cámara"}, {"nota", R.drawable.i_nota, "Nota"},
        {"raton", R.drawable.i_raton, "Ratón"}, {"calculadora", R.drawable.i_calculadora, "Calculadora"},
        {"colores", R.drawable.i_ojo, "Ocultar color"}, {"mover", R.drawable.i_mover, "Mover"},
        {"ubicar", R.drawable.i_ubicar, "Ubicar"}, {"ajustes_rapidos", R.drawable.i_ajustes, "Ajustes"},
        {"apagar", R.drawable.i_candado, "Bloquear"}, {"menu_apagado", R.drawable.i_apagado, "Apagado"}};
    /** Las que se encienden y apagan sin cerrar el panel. */
    private static final List<String> INTERRUPTORES = Arrays.asList("linterna", "girar", "vibracion", "despierta", "oscuro", "calido", "colores");
    private final Map<String, LinearLayout> fichas = new HashMap<>();

    void herramientas() {
        final int color = s.colorActual;
        LinearLayout l = hoja("Herramientas rápidas",
            redondo(R.drawable.i_ajustes, "Configurar Pestañas", Color.TRANSPARENT, accion("configurar")));
        final AudioManager am = (AudioManager) s.getSystemService(Context.AUDIO_SERVICE);
        barra(l, "Volumen multimedia", R.drawable.i_volumen, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC), am.getStreamVolume(AudioManager.STREAM_MUSIC),
            new Cambio() { public void a(int v) { am.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0); } });
        final ContentResolver cr = s.getContentResolver();
        if (Settings.System.canWrite(s)) {
            // Escala cuadrática, igual que el gesto: más precisión con poca luz.
            int b = Math.min(255, Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, 128));
            barra(l, "Brillo", R.drawable.i_brillo, 100, (int) Math.round(Math.sqrt(b / 255.0) * 100), new Cambio() {
                public void a(int v) {
                    Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                    Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, Math.max(1, Math.round(v * v * 255 / 10000f)));
                }
            });
        } else filaBotones(l, boton("Permitir cambiar el brillo", new View.OnClickListener() {
            public void onClick(View v) {
                cerrar();
                s.iniciar(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + s.getPackageName())));
            }
        }));
        LinearLayout m = Ui.caja(s, false);
        m.setBackground(Ui.fondo(s, 0x14FFFFFF, 28));
        m.setPadding(Ui.dp(s, 10), Ui.dp(s, 4), Ui.dp(s, 10), Ui.dp(s, 4));
        View[] ms = {redondo(R.drawable.i_m_anterior, "Canción anterior", Color.TRANSPARENT, tecla(KeyEvent.KEYCODE_MEDIA_PREVIOUS)),
            redondo(R.drawable.i_m_pausa, "Reproducir o pausar", Color.TRANSPARENT, tecla(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)),
            redondo(R.drawable.i_m_siguiente, "Canción siguiente", Color.TRANSPARENT, tecla(KeyEvent.KEYCODE_MEDIA_NEXT))};
        for (View v : ms) m.addView(v, new LinearLayout.LayoutParams(0, Ui.dp(s, 48), 1));
        LinearLayout.LayoutParams pm = new LinearLayout.LayoutParams(-1, -2);
        pm.setMargins(Ui.dp(s, 4), Ui.dp(s, 5), Ui.dp(s, 4), Ui.dp(s, 8));
        l.addView(m, pm);

        fichas.clear();
        LinearLayout fila = null;
        for (int k = 0; k < FICHAS.length; k++) {
            if (k % 4 == 0) { fila = Ui.caja(s, false); l.addView(fila, new LinearLayout.LayoutParams(-1, -2)); }
            fila.addView(ficha((String) FICHAS[k][0], (Integer) FICHAS[k][1], (String) FICHAS[k][2]), new LinearLayout.LayoutParams(0, -2, 1));
        }
        repintar(color);
        final int maximo = s.pantalla().y - Ui.dp(s, 110);
        ScrollView sv = new ScrollView(s) { // en horizontal no cabe entero
            @Override protected void onMeasure(int w, int alto) {
                super.onMeasure(w, View.MeasureSpec.makeMeasureSpec(maximo, View.MeasureSpec.AT_MOST));
            }
        };
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(l);
        mostrarHoja(sv);
    }
    private LinearLayout ficha(final String accion, int icono, String nombre) {
        LinearLayout f = Ui.caja(s, true);
        f.setGravity(Gravity.CENTER_HORIZONTAL);
        f.setPadding(0, Ui.dp(s, 5), 0, Ui.dp(s, 5));
        ImageView im = Ui.icono(s, icono, Color.WHITE);
        f.addView(im, new LinearLayout.LayoutParams(Ui.dp(s, 54), Ui.dp(s, 54)));
        TextView t = Ui.texto(s, nombre, 12, 0xFFE3E6EA);
        t.setGravity(Gravity.CENTER); t.setMaxLines(1); t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.setPadding(0, Ui.dp(s, 5), 0, 0);
        f.addView(t, new LinearLayout.LayoutParams(-1, -2));
        f.setTag(nombre);
        f.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            boolean sePuede = INTERRUPTORES.contains(accion) && !(accion.equals("girar") && !Settings.System.canWrite(s));
            if (!sePuede) { cerrar(); s.ejecutar(accion); return; }
            s.hacer(accion);
            repintar(s.colorActual);
            // La linterna avisa de su estado un poco después.
            s.h.postDelayed(new Runnable() { public void run() { if (abierto != null) repintar(s.colorActual); } }, 250);
        } });
        fichas.put(accion, f);
        return f;
    }
    private void repintar(int color) {
        for (Map.Entry<String, LinearLayout> e : fichas.entrySet()) {
            boolean on = s.encendido(e.getKey());
            ImageView im = (ImageView) e.getValue().getChildAt(0);
            Ui.pulsable(im, on ? color : 0xFF3A3F47, on ? 18 : 27); // encendida: cuadrada suave y de color
            im.setClickable(false);
            im.setColorFilter(on ? Ui.encima(color) : Color.WHITE);
            e.getValue().setSelected(on);
            e.getValue().setContentDescription(e.getValue().getTag() + (INTERRUPTORES.contains(e.getKey()) ? on ? ", activado" : ", desactivado" : ""));
        }
    }
    private View.OnClickListener tecla(final int k) {
        return new View.OnClickListener() { public void onClick(View v) { s.musica(k); } };
    }
    private interface Cambio { void a(int v); }
    private void barra(LinearLayout l, String titulo, int icono, int max, int valor, final Cambio c) {
        SeekBar b = new Barra(s, icono, s.colorActual);
        b.setMax(max); b.setProgress(valor);
        b.setContentDescription(titulo);
        b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar x, int v, boolean usuario) {
                if (!usuario) return;
                try { c.a(v); } catch (SecurityException e) { s.aviso("El modo No molestar bloquea este cambio"); }
            }
            public void onStartTrackingTouch(SeekBar x) {}
            public void onStopTrackingTouch(SeekBar x) {}
        });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, Ui.dp(s, 50));
        p.setMargins(Ui.dp(s, 4), Ui.dp(s, 5), Ui.dp(s, 4), Ui.dp(s, 5));
        l.addView(b, p);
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
        l.setBackground(Ui.panel(s, 30));
        l.setPadding(Ui.dp(s, 6), Ui.dp(s, 4), Ui.dp(s, 6), Ui.dp(s, 4));
        Object[][] bs = {{R.drawable.i_atras, "Atrás", "atras"}, {R.drawable.i_inicio, "Inicio", "inicio"},
            {R.drawable.i_recientes, "Recientes", "recientes"}, {R.drawable.i_cerrar, "Cerrar botones", "flotante"}};
        for (final Object[] b : bs) {
            View t = redondo((Integer) b[0], (String) b[1], Color.TRANSPARENT, null);
            t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                // Se difiere: cerrar la ventana dentro de su propio toque da problemas.
                s.h.post(new Runnable() { public void run() { s.ejecutar((String) b[2]); } });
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
