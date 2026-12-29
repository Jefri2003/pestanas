package app.pestanas;

import android.accessibilityservice.*;
import android.net.Uri;
import android.provider.AlarmClock;
import android.provider.MediaStore;
import android.app.SearchManager;
import android.content.*;
import android.content.pm.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.hardware.camera2.*;
import android.media.AudioManager;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.view.accessibility.*;
import android.widget.*;
import java.util.*;

public class PestanasService extends AccessibilityService implements SharedPreferences.OnSharedPreferenceChangeListener {
    final Handler h = new Handler(Looper.getMainLooper());
    private WindowManager wm;
    private Paneles paneles;
    private Raton raton;
    private Animacion anim;
    private boolean ladoDerecho = true;
    /** Color de la última pestaña usada; los paneles lo toman como acento. */
    int colorActual = Config.COLORES[0];
    private final List<View> pestanas = new ArrayList<>();
    private TextView pista;
    private String frente = "";
    final LinkedList<String> usadas = new LinkedList<>();
    private CameraManager camara;
    private String idFlash;
    boolean linternaOn;
    private boolean pausado, teclado, moviendo;
    private View listo;
    /** El servicio en marcha, para que la pantalla de ajustes le pida cosas. */
    static PestanasService actual;
    private final Runnable mirarTeclado = new Runnable() { public void run() { comprobarTeclado(); } };
    private View despierta, filtro;
    private String tipoFiltro = "";

    private final Runnable rehacer = new Runnable() { public void run() { construir(); } };
    private final CameraManager.TorchCallback estadoLinterna = new CameraManager.TorchCallback() {
        @Override public void onTorchModeChanged(String id, boolean on) { if (id.equals(idFlash)) linternaOn = on; }
    };

    // ---------- ciclo de vida ----------
    @Override public void onCreate() { super.onCreate(); setTheme(R.style.Tema); }
    @Override protected void onServiceConnected() {
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        paneles = new Paneles(this, wm);
        raton = new Raton(this, wm);
        anim = new Animacion(this);
        wm.addView(anim, ventana(-1, -1, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE));
        camara = (CameraManager) getSystemService(CAMERA_SERVICE);
        buscarFlash();
        if (camara != null) camara.registerTorchCallback(estadoLinterna, h);
        Config.p(this).registerOnSharedPreferenceChangeListener(this);
        actual = this;
        vigilarTeclado();
        construir();
        ubicar();
    }
    @Override public boolean onUnbind(Intent i) { limpiar(); return super.onUnbind(i); }
    @Override public void onDestroy() { limpiar(); super.onDestroy(); }
    private void limpiar() {
        if (wm == null) return;
        h.removeCallbacksAndMessages(null);
        if (listo != null) { wm.removeViewImmediate(listo); listo = null; }
        if (actual == this) actual = null;
        raton.cerrar();
        anim.ocultar(); wm.removeViewImmediate(anim);
        Config.p(this).unregisterOnSharedPreferenceChangeListener(this);
        if (camara != null) camara.unregisterTorchCallback(estadoLinterna);
        quitarPestanas();
        paneles.cerrar(); paneles.cerrarFlotante();
        if (despierta != null) { wm.removeViewImmediate(despierta); despierta = null; }
        quitarFiltro();
        wm = null;
    }
    @Override public void onInterrupt() {}
    @Override public void onSharedPreferenceChanged(SharedPreferences p, String k) {
        if ("teclado".equals(k) || k == null) vigilarTeclado();
        h.removeCallbacks(rehacer); h.postDelayed(rehacer, 60);
    }
    @Override public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        if (wm == null) return;
        paneles.cerrar();
        raton.cerrar();
        h.removeCallbacks(rehacer); h.postDelayed(rehacer, 150);
    }

    /** Solo pide a Android la lista de ventanas si la opción está activada. */
    private void vigilarTeclado() {
        AccessibilityServiceInfo si = getServiceInfo();
        if (si == null) return;
        boolean ver = Config.p(this).getBoolean("teclado", true);
        int f = AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;
        si.flags = ver ? si.flags | f : si.flags & ~f;
        setServiceInfo(si);
        if (!ver) teclado = false;
    }
    private void comprobarTeclado() {
        if (wm == null) return;
        boolean hay = false;
        if (Config.p(this).getBoolean("teclado", true))
            for (AccessibilityWindowInfo w : getWindows()) {
                if (w.getType() != AccessibilityWindowInfo.TYPE_INPUT_METHOD) continue;
                Rect r = new Rect();
                w.getBoundsInScreen(r);
                if (r.height() > Ui.dp(this, 100)) hay = true; // descarta barras pequeñas
            }
        if (hay != teclado) { teclado = hay; visibilidad(); }
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e.getEventType() == AccessibilityEvent.TYPE_WINDOWS_CHANGED) {
            h.removeCallbacks(mirarTeclado); h.postDelayed(mirarTeclado, 80);
            return;
        }
        if (e.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || e.getPackageName() == null) return;
        String pk = e.getPackageName().toString();
        if (pk.equals(getPackageName())) {
            // Los paneles también emiten eventos; solo cuentan las pantallas de la app.
            if (e.getClassName() == null || !e.getClassName().toString().endsWith("Activity")) return;
        }
        boolean lanzable = getPackageManager().getLaunchIntentForPackage(pk) != null;
        if (!lanzable && !esInicio(pk)) return; // teclado, barra de estado, diálogos del sistema
        if (pk.equals(frente)) return;
        frente = pk;
        if (lanzable && !esInicio(pk) && !pk.equals(getPackageName())) {
            usadas.remove(pk); usadas.addFirst(pk);
            if (usadas.size() > 12) usadas.removeLast();
        }
        visibilidad();
    }
    private boolean esInicio(String pk) {
        ResolveInfo r = getPackageManager().resolveActivity(
            new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY);
        return r != null && pk.equals(r.activityInfo.packageName);
    }

    // ---------- pestañas ----------
    Point pantalla() {
        Point p = new Point();
        wm.getDefaultDisplay().getRealSize(p);
        return p;
    }
    static WindowManager.LayoutParams ventana(int w, int alto, int extra) {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(w, alto,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | extra,
            PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.LEFT;
        p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        return p;
    }
    void construir() {
        if (wm == null) return;
        quitarPestanas();
        Point sc = pantalla();
        for (int i = 0; i < Config.TOTAL; i++) {
            if (!Config.encendida(this, i)) continue;
            int w = Ui.dp(this, Config.ancho(this, i)), alto = Math.min(Ui.dp(this, Config.alto(this, i)), sc.y);
            WindowManager.LayoutParams p = ventana(w, alto, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL);
            p.x = i % 2 == 0 ? 0 : sc.x - w;
            p.y = Math.max(0, Math.min(sc.y - alto, sc.y * Config.posicion(this, i) / 100 - alto / 2));
            View v = new Pestana(i);
            wm.addView(v, p);
            pestanas.add(v);
        }
        pista = Ui.texto(this, "", 16, Color.WHITE);
        pista.setBackground(Ui.fondo(this, 0xF01E2023, 18));
        pista.setPadding(Ui.dp(this, 16), Ui.dp(this, 9), Ui.dp(this, 16), Ui.dp(this, 9));
        pista.setVisibility(View.GONE);
        WindowManager.LayoutParams p = ventana(-2, -2, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
        p.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        p.y = sc.y / 8;
        wm.addView(pista, p);
        visibilidad();
    }
    private void quitarPestanas() {
        for (View v : pestanas) wm.removeViewImmediate(v);
        pestanas.clear();
        if (pista != null) { wm.removeViewImmediate(pista); pista = null; }
    }
    /** Señala las pestañas visibles, aunque sus colores estén ocultos. */
    void ubicar() {
        List<RectF> zonas = new ArrayList<>();
        List<Integer> colores = new ArrayList<>(), estilos = new ArrayList<>();
        for (View v : pestanas) {
            if (v.getVisibility() != View.VISIBLE) continue;
            WindowManager.LayoutParams p = (WindowManager.LayoutParams) v.getLayoutParams();
            zonas.add(new RectF(p.x, p.y, p.x + p.width, p.y + p.height));
            colores.add(Config.color(this, ((Pestana) v).i));
            estilos.add(Config.estilo(this, ((Pestana) v).i));
        }
        if (!zonas.isEmpty()) anim.ubicar(zonas, colores, estilos);
    }
    private boolean animar() { return Config.p(this).getBoolean("animacion", true); }
    void pestanasTocables(boolean si) {
        for (View v : pestanas) {
            WindowManager.LayoutParams p = (WindowManager.LayoutParams) v.getLayoutParams();
            int f = WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
            p.flags = si ? p.flags & ~f : p.flags | f;
            wm.updateViewLayout(v, p);
        }
    }
    private void visibilidad() {
        Point sc = pantalla();
        boolean ver = moviendo || !pausado && !teclado && Config.activo(this) && !Config.apps(this, "excepciones").contains(frente)
            && !(sc.x > sc.y && Config.p(this).getBoolean("horizontal", false));
        for (View v : pestanas) v.setVisibility(ver ? View.VISIBLE : View.GONE);
    }
    /** Oculta lo nuestro, espera a que se redibuje, ejecuta y lo devuelve. */
    private void sinPestanas(final Runnable r) {
        for (View v : pestanas) v.setVisibility(View.GONE);
        paneles.verFlotante(false);
        raton.ver(false);
        anim.ocultar();
        if (filtro != null) filtro.setVisibility(View.GONE);
        h.postDelayed(r, 200);
        h.postDelayed(new Runnable() { public void run() { if (wm != null) {
            visibilidad(); paneles.verFlotante(true); raton.ver(true);
            if (filtro != null) filtro.setVisibility(View.VISIBLE);
        } } }, 1100);
    }

    private final class Pestana extends View {
        private final int i;
        private float x0, y0;
        private long toque = -1000;
        private int ultima = Gesto.NINGUNO;
        private boolean pulsada, hecho;
        private final Runnable mantener = new Runnable() { public void run() {
            String a = Config.accionEn(getContext(), i, Gesto.PULSADO, frente);
            if (!pulsada || ultima != Gesto.NINGUNO || a.equals("nada")) return;
            hecho = true;
            if (a.startsWith("desliz_")) { empezarAjuste(a.equals("desliz_volumen")); return; }
            if (Config.p(getContext()).getBoolean("vibrar", true)) vibrar();
            anim.soltar(true);
            ejecutar(a);
        } };
        private final int op, color, estilo;

        Pestana(int i) {
            super(PestanasService.this);
            this.i = i;
            op = moviendo ? 255 : Config.invisible(getContext()) ? 0 : Config.opacidad(getContext(), i) * 255 / 100;
            color = Config.color(getContext(), i);
            estilo = Config.estilo(getContext(), i);
        }
        @Override protected void onDraw(Canvas c) {
            int a = pulsada && op > 0 ? Math.min(255, op + 70) : op;
            Estilo.dibujar(c, estilo, new RectF(0, 0, getWidth(), getHeight()), i % 2 == 1, color, a, getResources().getDisplayMetrics().density);
        }
        @Override protected void onLayout(boolean ch, int l, int t, int r, int b) {
            if (Build.VERSION.SDK_INT >= 29)
                setSystemGestureExclusionRects(Collections.singletonList(new Rect(0, 0, r - l, b - t)));
        }
        // Ajuste continuo: volumen o brillo mientras el dedo sigue puesto.
        private boolean ajustando, esVolumen;
        private float inicio;
        private int previo;
        private void empezarAjuste(boolean volumen) {
            if (!volumen && !puedeAjustar()) return;
            esVolumen = volumen; ajustando = true; previo = -1;
            inicio = volumen
                ? audio().getStreamVolume(AudioManager.STREAM_MUSIC) / (float) audio().getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                : (float) Math.sqrt(Math.min(255, Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 128)) / 255f);
            if (Config.p(getContext()).getBoolean("vibrar", true)) vibrar();
            texto((volumen ? "Volumen " : "Brillo ") + Math.round(inicio * 100) + " %");
        }
        private void ajustar(float y) {
            float f = Math.max(0, Math.min(1, inicio + (y0 - y) / Ui.dp(getContext(), 220)));
            int v = esVolumen ? Math.round(f * audio().getStreamMaxVolume(AudioManager.STREAM_MUSIC)) : Math.max(1, Math.round(f * f * 255));
            texto((esVolumen ? "Volumen " : "Brillo ") + Math.round(f * 100) + " %");
            if (v == previo) return;
            previo = v;
            try {
                if (esVolumen) audio().setStreamVolume(AudioManager.STREAM_MUSIC, v, 0);
                else {
                    Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                    Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, v);
                }
            } catch (SecurityException e) { aviso("El teléfono bloquea este cambio"); }
        }
        private int yVentana;
        private void arrastrar(MotionEvent e) {
            WindowManager.LayoutParams p = (WindowManager.LayoutParams) getLayoutParams();
            int alto = pantalla().y;
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { y0 = e.getRawY(); yVentana = p.y; }
            else if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
                p.y = Math.max(0, Math.min(alto - getHeight(), yVentana + Math.round(e.getRawY() - y0)));
                wm.updateViewLayout(this, p);
            } else if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                int pos = Math.round((p.y + getHeight() / 2f) * 100 / alto);
                Config.p(getContext()).edit().putInt(i + "_pos", Math.max(5, Math.min(95, pos))).apply();
            }
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            if (moviendo) { arrastrar(e); return true; }
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    ladoDerecho = i % 2 == 1; colorActual = color;
                    x0 = e.getRawX(); y0 = e.getRawY(); ultima = Gesto.NINGUNO; pulsada = true; hecho = false; invalidate();
                    if (animar()) anim.empezar(i % 2 == 1, x0, y0, Config.color(getContext(), i));
                    h.postDelayed(mantener, 500); return true;
                case MotionEvent.ACTION_MOVE: {
                    if (ajustando) { ajustar(e.getRawY()); anim.dedo(e.getRawX(), e.getRawY(), true, false); }
                    if (hecho) return true;
                    if (Math.hypot(e.getRawX() - x0, e.getRawY() - y0) > Ui.dp(getContext(), 12)) h.removeCallbacks(mantener);
                    int g = leer(e);
                    if (g != ultima) {
                        ultima = g;
                        mostrarPista(g == Gesto.NINGUNO ? null : accionDe(g));
                        if (g != Gesto.NINGUNO && Config.p(getContext()).getBoolean("vibrar", true))
                            vibrar();
                    }
                    anim.dedo(e.getRawX(), e.getRawY(), hace(g), g >= Gesto.LARGO
                        && !Config.accionEn(getContext(), i, g, frente).equals("nada"));
                    return true;
                }
                case MotionEvent.ACTION_UP: {
                    int g = leer(e);
                    soltar(ajustando || hace(g));
                    if (hecho) return true;
                    if (g != Gesto.NINGUNO) { toque = -1000; ejecutar(accionDe(g)); }
                    else if (Math.hypot(e.getRawX() - x0, e.getRawY() - y0) <= Ui.dp(getContext(), 12)) {
                        if (e.getEventTime() - toque < 400) { toque = -1000; ejecutar(Config.accionEn(getContext(), i, Gesto.DOBLE, frente)); }
                        else toque = e.getEventTime();
                    }
                    return true;
                }
                case MotionEvent.ACTION_CANCEL: soltar(false); return true;
            }
            return true;
        }
        private boolean hace(int g) { return g != Gesto.NINGUNO && !accionDe(g).equals("nada"); }
        private void soltar(boolean exito) { anim.soltar(exito); h.removeCallbacks(mantener); ajustando = false; pulsada = false; mostrarPista(null); invalidate(); }
        private int leer(MotionEvent e) {
            float dx = e.getRawX() - x0;
            return Gesto.clasificar(i % 2 == 0 ? dx : -dx, e.getRawY() - y0, Ui.dp(getContext(), 22),
                Ui.dp(getContext(), Config.p(getContext()).getInt("largo", 130)));
        }
        /** Si el gesto largo no tiene acción, vale la del corto. */
        private String accionDe(int g) {
            String a = Config.accionEn(getContext(), i, g, frente);
            return g >= Gesto.LARGO && a.equals("nada") ? Config.accionEn(getContext(), i, g - Gesto.LARGO, frente) : a;
        }
    }
    private void vibrar() {
        Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        if (v != null && v.hasVibrator()) v.vibrate(VibrationEffect.createOneShot(12, VibrationEffect.DEFAULT_AMPLITUDE));
    }
    private void texto(String s) {
        if (pista == null) return;
        if (animar()) { anim.etiqueta(s); return; }
        pista.setText(s); pista.setVisibility(View.VISIBLE);
    }
    /** Modo para recolocar las pestañas arrastrándolas. */
    void mover(boolean si) {
        if (wm == null || si == moviendo) return;
        moviendo = si;
        construir();
        if (!si) { if (listo != null) { wm.removeViewImmediate(listo); listo = null; } ubicar(); return; }
        listo = paneles.boton("Arrastra las pestañas arriba o abajo\n\nToca aquí cuando esté LISTO", new View.OnClickListener() {
            public void onClick(View v) { h.post(new Runnable() { public void run() { mover(false); } }); }
        });
        WindowManager.LayoutParams p = ventana(Ui.dp(this, 270), -2, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL);
        p.gravity = Gravity.CENTER;
        wm.addView(listo, p);
    }
    private void mostrarPista(String accion) {
        if (pista == null) return;
        boolean ver = accion != null && !accion.equals("nada") && Config.p(this).getBoolean("pista", true);
        if (animar()) { anim.etiqueta(ver ? Config.nombre(this, accion) : null); return; }
        if (ver) pista.setText(Config.nombre(this, accion));
        pista.setVisibility(ver ? View.VISIBLE : View.GONE);
    }

    // ---------- acciones ----------
    void aviso(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    void global(int a) { if (!performGlobalAction(a)) aviso("Tu teléfono no permite esta acción"); }

    void abrirApp(String pk) {
        Intent i = getPackageManager().getLaunchIntentForPackage(pk);
        if (i == null) aviso("Esa app ya no está instalada");
        else iniciar(i);
    }
    void iniciar(Intent i) {
        try { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
        catch (ActivityNotFoundException | SecurityException e) { aviso("No se pudo abrir"); }
    }

    /** Estado de las acciones que se encienden y apagan. */
    boolean encendido(String a) {
        switch (a) {
            case "linterna": return linternaOn;
            case "girar": return Settings.System.getInt(getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, 0) == 1;
            case "vibracion": return audio().getRingerMode() != AudioManager.RINGER_MODE_NORMAL;
            case "despierta": return despierta != null;
            case "oscuro": case "calido": return filtro != null && tipoFiltro.equals(a);
            case "colores": return Config.invisible(this);
            default: return false;
        }
    }
    void ejecutar(String a) { paneles.cerrar(); hacer(a); }
    /** Igual que ejecutar, pero deja abierto el panel. */
    void hacer(String a) {
        if (a.startsWith("app:")) { abrirApp(a.substring(4)); return; }
        if (a.startsWith("web:")) { iniciar(new Intent(Intent.ACTION_VIEW, Uri.parse(a.substring(4)))); return; }
        if (a.startsWith("tel:")) { iniciar(new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", a.substring(4), null))); return; }
        switch (a) {
            case "atras": global(GLOBAL_ACTION_BACK); break;
            case "inicio": global(GLOBAL_ACTION_HOME); break;
            case "recientes": global(GLOBAL_ACTION_RECENTS); break;
            case "notificaciones": global(GLOBAL_ACTION_NOTIFICATIONS); break;
            case "ajustes_rapidos": global(GLOBAL_ACTION_QUICK_SETTINGS); break;
            case "menu_apagado": global(GLOBAL_ACTION_POWER_DIALOG); break;
            case "apagar": global(GLOBAL_ACTION_LOCK_SCREEN); break;
            case "dividir": global(GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN); break;
            case "captura":
                sinPestanas(new Runnable() { public void run() { global(GLOBAL_ACTION_TAKE_SCREENSHOT); } }); break;
            case "seleccion": recortar(); break;
            case "tareas": if (usadas.isEmpty()) global(GLOBAL_ACTION_RECENTS); else paneles.apps("Apps recientes", usadas, false); break;
            case "anterior": anterior(); break;
            case "lanzador": paneles.apps("Iniciador rápido", Config.apps(this, "lanzador"), true); break;
            case "herramientas": paneles.herramientas(); break;
            case "flotante": paneles.alternarFlotante(); break;
            case "linterna": linterna(); break;
            case "asistente": asistente(); break;
            case "vol_mas": volumen(AudioManager.ADJUST_RAISE); break;
            case "vol_menos": volumen(AudioManager.ADJUST_LOWER); break;
            case "pausa": musica(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE); break;
            case "siguiente": musica(KeyEvent.KEYCODE_MEDIA_NEXT); break;
            case "cancion_anterior": musica(KeyEvent.KEYCODE_MEDIA_PREVIOUS); break;
            case "silenciar": audio().adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_TOGGLE_MUTE, AudioManager.FLAG_SHOW_UI); break;
            case "vibracion": vibracion(); break;
            case "brillo_mas": brillo(30); break;
            case "brillo_menos": brillo(-30); break;
            case "girar": girar(); break;
            case "despierta": mantenerDespierta(); break;
            case "camara": iniciar(new Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)); break;
            case "internet": iniciar(new Intent(Build.VERSION.SDK_INT >= 29
                ? Settings.Panel.ACTION_INTERNET_CONNECTIVITY : Settings.ACTION_WIFI_SETTINGS)); break;
            case "colores":
                Config.alternarColores(this);
                aviso(Config.invisible(this) ? "Colores ocultos" : "Colores visibles"); break;
            case "pausar":
                pausado = true; visibilidad();
                h.postDelayed(new Runnable() { public void run() { pausado = false; if (wm != null) visibilidad(); } }, 10000); break;
            case "raton": if (raton.abierto()) raton.cerrar(); else raton.abrir(ladoDerecho); break;
            case "ubicar": ubicar(); break;
            case "mover": mover(true); break;
            case "subir": recorrer(true); break;
            case "bajar": recorrer(false); break;
            case "oscuro": filtrar(a, 0x90000000, "Pantalla extra oscura"); break;
            case "calido": filtrar(a, 0x38FF8A00, "Filtro cálido"); break;
            case "panel_vol": audio().adjustSuggestedStreamVolume(AudioManager.ADJUST_SAME, AudioManager.STREAM_MUSIC, AudioManager.FLAG_SHOW_UI); break;
            case "llamada":
                if (Build.VERSION.SDK_INT < 31) aviso("Esta acción necesita Android 12 o superior");
                else global(GLOBAL_ACTION_KEYCODE_HEADSETHOOK);
                break;
            case "nota": iniciar(new Intent(this, NotaActivity.class)); break;
            case "buscar": iniciar(new Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, "")); break;
            case "video": iniciar(new Intent(MediaStore.INTENT_ACTION_VIDEO_CAMERA)); break;
            case "calculadora": iniciar(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR)); break;
            case "calendario": iniciar(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)); break;
            case "alarmas": iniciar(new Intent(AlarmClock.ACTION_SHOW_ALARMS)); break;
            case "temporizador": iniciar(new Intent(AlarmClock.ACTION_SET_TIMER)); break;
            case "bluetooth": iniciar(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)); break;
            case "bateria": iniciar(new Intent(Intent.ACTION_POWER_USAGE_SUMMARY)); break;
            case "ajustes": iniciar(new Intent(Settings.ACTION_SETTINGS)); break;
            case "info_app":
                if (frente.isEmpty()) aviso("Abre primero una app");
                else iniciar(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + frente)));
                break;
            case "configurar": iniciar(new Intent(this, MainActivity.class)); break;
            default: break;
        }
    }
    /** Varios deslizamientos rápidos por el centro, como haría el dedo. */
    private void recorrer(boolean arriba) {
        Point sc = pantalla();
        Path p = new Path();
        p.moveTo(sc.x / 2f, sc.y * (arriba ? .35f : .75f));
        p.lineTo(sc.x / 2f, sc.y * (arriba ? .75f : .35f));
        GestureDescription.Builder b = new GestureDescription.Builder();
        for (int k = 0; k < (arriba ? 5 : 2); k++) b.addStroke(new GestureDescription.StrokeDescription(p, 50 + k * 220, 70));
        if (!dispatchGesture(b.build(), null, null)) aviso("Tu teléfono no permite esta acción");
    }
    private void quitarFiltro() { if (filtro != null) { wm.removeViewImmediate(filtro); filtro = null; } }
    private void filtrar(String tipo, int color, String nombre) {
        boolean quitar = filtro != null && tipo.equals(tipoFiltro);
        quitarFiltro();
        aviso(nombre + (quitar ? ": desactivado" : ": activado"));
        if (quitar) return;
        tipoFiltro = tipo;
        filtro = new View(this);
        filtro.setBackgroundColor(color);
        wm.addView(filtro, ventana(-1, -1, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE));
    }
    private void vibracion() {
        try {
            boolean sonaba = audio().getRingerMode() == AudioManager.RINGER_MODE_NORMAL;
            audio().setRingerMode(sonaba ? AudioManager.RINGER_MODE_VIBRATE : AudioManager.RINGER_MODE_NORMAL);
            aviso(sonaba ? "Modo vibración" : "Modo sonido");
        } catch (SecurityException e) { aviso("El modo No molestar bloquea este cambio"); }
    }
    private boolean puedeAjustar() {
        if (Settings.System.canWrite(this)) return true;
        aviso("Permite a Pestañas modificar los ajustes");
        iniciar(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, android.net.Uri.parse("package:" + getPackageName())));
        return false;
    }
    private void brillo(int cambio) {
        if (!puedeAjustar()) return;
        int v = Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 128) + cambio;
        v = Math.max(5, Math.min(255, v));
        Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
        Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, v);
        aviso("Brillo " + v * 100 / 255 + " %");
    }
    private void girar() {
        if (!puedeAjustar()) return;
        int v = 1 - Settings.System.getInt(getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, 0);
        Settings.System.putInt(getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, v);
        aviso(v == 1 ? "Giro automático activado" : "Giro automático desactivado");
    }
    /** Una ventana de 1 píxel impide que la pantalla se apague sola. */
    private void mantenerDespierta() {
        if (despierta != null) {
            wm.removeViewImmediate(despierta); despierta = null;
            aviso("La pantalla vuelve a apagarse sola");
            return;
        }
        despierta = new View(this);
        wm.addView(despierta, ventana(1, 1, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON));
        aviso("La pantalla se mantendrá encendida");
    }
    private void anterior() {
        for (String pk : usadas) if (!pk.equals(frente)) { abrirApp(pk); return; }
        aviso("Todavía no hay una app anterior");
    }
    private void asistente() {
        Intent i = new Intent(Intent.ACTION_VOICE_COMMAND).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { startActivity(i); }
        catch (ActivityNotFoundException | SecurityException e) { iniciar(new Intent(Intent.ACTION_ASSIST)); }
    }
    private AudioManager audio() { return (AudioManager) getSystemService(AUDIO_SERVICE); }
    private void volumen(int dir) { audio().adjustSuggestedStreamVolume(dir, AudioManager.USE_DEFAULT_STREAM_TYPE, AudioManager.FLAG_SHOW_UI); }
    void musica(int tecla) {
        audio().dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, tecla));
        audio().dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, tecla));
    }
    private void buscarFlash() {
        if (camara == null) return;
        try {
            for (String id : camara.getCameraIdList())
                if (Boolean.TRUE.equals(camara.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE))) {
                    idFlash = id; return;
                }
        } catch (CameraAccessException | IllegalArgumentException e) { idFlash = null; }
    }
    void linterna() {
        if (idFlash == null) buscarFlash();
        if (idFlash == null) { aviso("No encuentro la linterna"); return; }
        try { camara.setTorchMode(idFlash, !linternaOn); }
        catch (CameraAccessException | IllegalArgumentException e) { aviso("Otra app está usando la cámara"); }
    }
    private void recortar() {
        if (Build.VERSION.SDK_INT < 30) { aviso("El recorte necesita Android 11 o superior"); return; }
        sinPestanas(new Runnable() { public void run() {
            takeScreenshot(Display.DEFAULT_DISPLAY, getMainExecutor(), new TakeScreenshotCallback() {
                @Override public void onSuccess(ScreenshotResult r) {
                    Bitmap b = null;
                    try {
                        Bitmap hw = Bitmap.wrapHardwareBuffer(r.getHardwareBuffer(), r.getColorSpace());
                        if (hw != null) b = hw.copy(Bitmap.Config.ARGB_8888, false);
                    } catch (IllegalArgumentException e) { b = null; }
                    r.getHardwareBuffer().close();
                    if (b == null || wm == null) aviso("No se pudo capturar"); else paneles.recorte(b);
                }
                @Override public void onFailure(int codigo) { aviso("No se pudo capturar esta pantalla"); }
            });
        }});
    }
}
