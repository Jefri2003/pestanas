package app.pestanas;

import static org.junit.Assert.*;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.view.accessibility.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.shadows.*;
import org.robolectric.shadow.api.Shadow;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@org.robolectric.annotation.Config(sdk = 34, qualifiers = "es-w393dp-h873dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PruebaTest {
    PestanasService s; ShadowAccessibilityService sh;
    List<View> ventanas() throws Exception {
        Class<?> g = Class.forName("android.view.WindowManagerGlobal");
        Object o = g.getMethod("getInstance").invoke(null);
        java.lang.reflect.Field f = g.getDeclaredField("mViews"); f.setAccessible(true);
        List<View> l = new ArrayList<>((List<View>) f.get(o)); l.removeIf(v -> v instanceof Animacion); return l;
    }
    void espera(long ms) {
        if (ShadowChoreographer.isPaused()) { for (long t = 0; t < ms; t += 16) shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(16)); return; }
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(ms)); }
    @Before public void arranca() {
        instalar("com.uno", "Uno"); instalar("com.dos", "Dos"); instalar("com.tres", "Tres");
        s = Robolectric.buildService(PestanasService.class).create().get();
        sh = shadowOf(s); s.onServiceConnected(); espera(300);
    }
    void instalar(String pk, String n) {
        ShadowPackageManager pm = shadowOf(RuntimeEnvironment.getApplication().getPackageManager());
        PackageInfo pi = new PackageInfo(); pi.packageName = pk; pi.applicationInfo = new ApplicationInfo();
        pi.applicationInfo.packageName = pk; pi.applicationInfo.name = n; pi.applicationInfo.nonLocalizedLabel = n;
        pi.applicationInfo.flags = ApplicationInfo.FLAG_INSTALLED;
        pm.installPackage(pi); ComponentName cn = new ComponentName(pk, pk + ".Main"); pm.addActivityIfNotPresent(cn);
        IntentFilter f = new IntentFilter(Intent.ACTION_MAIN); f.addCategory(Intent.CATEGORY_LAUNCHER);
        try { pm.addIntentFilterForActivity(cn, f); } catch (Exception e) { throw new RuntimeException(e); }
    }
    void abre(String pk) {
        AccessibilityEvent e = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED);
        e.setPackageName(pk); e.setClassName(pk + ".MainActivity"); s.onAccessibilityEvent(e);
    }
    void desliza(int i, float haciaDp, float dyDp) throws Exception {
        List<View> ps = ventanas(); ps.removeIf(w -> !w.getClass().getSimpleName().equals("Pestana"));
        View v = ps.get(i); float d = s.getResources().getDisplayMetrics().density;
        float dx = (i % 2 == 0 ? 1 : -1) * haciaDp * d;
        for (int k = 0; k < 4; k++) {
            int a = k == 0 ? MotionEvent.ACTION_DOWN : k == 3 ? MotionEvent.ACTION_UP : MotionEvent.ACTION_MOVE;
            float q = Math.min(1, k / 2f);
            v.dispatchTouchEvent(MotionEvent.obtain(0, k * 20, a, 5 + dx * q, 50 + dyDp * d * q, 0));
        }
        espera(1500);
    }
    List<Integer> hechas() { return sh.getGlobalActionsPerformed(); }

    @Test public void gestos() {
        assertEquals(0, Gesto.clasificar(50, 0, 22, 130)); assertEquals(1, Gesto.clasificar(50, -50, 22, 130));
        assertEquals(2, Gesto.clasificar(50, 50, 22, 130)); assertEquals(3, Gesto.clasificar(200, 0, 22, 130));
        assertEquals(-1, Gesto.clasificar(10, 5, 22, 130)); assertEquals(-1, Gesto.clasificar(-90, 5, 22, 130));
    }
    @Test public void accionesDeCadaPestana() throws Exception {
        assertEquals(7, ventanas().size());
        desliza(0, 60, 0); desliza(0, 60, -60); desliza(1, 60, 60); desliza(2, 60, 60); desliza(4, 60, -60); desliza(4, 60, 60);
        desliza(0, 200, 0); // largo sin asignar: cae al corto
        assertEquals(Arrays.asList(1, 3, 1, 9, 8, 7, 1), hechas());
        desliza(4, 60, 0); assertEquals(3, (int) hechas().get(7)); // sin historial, recientes del sistema
    }
    @Test public void paneles() throws Exception {
        desliza(2, 60, 0); assertEquals(8, ventanas().size()); foto("flotante");
        ((ViewGroup) ventanas().get(7)).getChildAt(0).performClick(); espera(50); assertEquals(1, (int) hechas().get(0));
        ((ViewGroup) ventanas().get(7)).getChildAt(3).performClick(); espera(50); assertEquals(7, ventanas().size());
        app.pestanas.Config.p(s).edit().putStringSet("lanzador", new HashSet<>(Arrays.asList("com.uno", "com.dos", "com.tres"))).commit(); espera(200);
        desliza(3, 60, 0); assertEquals(8, ventanas().size()); foto("lanzador");
        View panel = ventanas().get(7); // orden de pestañas intacto; Atrás cierra
        panel.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK)); assertEquals(7, ventanas().size());
        desliza(3, 60, 60); s.ejecutar("nada"); assertEquals(7, ventanas().size());
        abre("com.uno"); abre("com.dos"); desliza(4, 60, 0); foto("tareas"); assertEquals(8, ventanas().size());
        s.ejecutar("anterior");
        assertEquals("com.uno", shadowOf(RuntimeEnvironment.getApplication()).getNextStartedActivity().getComponent().getPackageName());
    }
    @Test public void excepcionesYApagado() throws Exception {
        app.pestanas.Config.p(s).edit().putStringSet("excepciones", new HashSet<>(Arrays.asList("com.dos"))).commit(); espera(200);
        abre("com.dos"); assertEquals(View.GONE, ventanas().get(0).getVisibility());
        abre("com.uno"); assertEquals(View.VISIBLE, ventanas().get(0).getVisibility());
        app.pestanas.Config.p(s).edit().putBoolean("activo", false).commit(); espera(200);
        assertEquals(View.GONE, ventanas().get(0).getVisibility());
        app.pestanas.Config.p(s).edit().putBoolean("3_on", false).commit(); espera(200); assertEquals(6, ventanas().size());
        s.onConfigurationChanged(s.getResources().getConfiguration()); espera(300);
        s.onUnbind(new Intent()); s.onDestroy(); assertEquals(0, ventanas().size());
    }
    @Test public void todasLasAcciones() throws Exception {
        for (String[] a : app.pestanas.Config.ACCIONES) { s.ejecutar(a[0]); espera(1500); }
        s.ejecutar("app:com.uno"); s.ejecutar("app:no.existe");
    }
    @Test public void coloresPausaYPulsado() throws Exception {
        s.ejecutar("colores"); espera(300); assertTrue(app.pestanas.Config.invisible(s));
        View v = ventanas().get(0); Bitmap b = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b)); assertEquals(0, b.getPixel(5, 100));
        desliza(0, 60, 0); assertEquals(Arrays.asList(1), hechas()); // invisible, pero funciona
        s.ejecutar("colores"); espera(300); v = ventanas().get(0); v.draw(new Canvas(b)); assertNotEquals(0, b.getPixel(5, 100));
        s.ejecutar("pausar"); assertEquals(View.GONE, ventanas().get(0).getVisibility());
        espera(10100); assertEquals(View.VISIBLE, ventanas().get(0).getVisibility());
        app.pestanas.Config.p(s).edit().putString("0_a6", "inicio").commit(); espera(300); v = ventanas().get(0);
        v.dispatchTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 5, 50, 0)); espera(600);
        v.dispatchTouchEvent(MotionEvent.obtain(0, 600, MotionEvent.ACTION_UP, 5, 50, 0));
        assertEquals(Arrays.asList(1, 2), hechas());
        desliza(0, 60, 0); assertEquals(Arrays.asList(1, 2, 1), hechas());
        s.ejecutar("despierta"); assertEquals(8, ventanas().size()); s.ejecutar("despierta"); assertEquals(7, ventanas().size());
    }
    void toque(View v, long t) {
        v.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, 5, 50, 0));
        v.dispatchTouchEvent(MotionEvent.obtain(t, t + 40, MotionEvent.ACTION_UP, 5, 50, 0)); espera(50);
    }
    Intent lanzado() { return shadowOf(RuntimeEnvironment.getApplication()).getNextStartedActivity(); }
    @Test public void dobleToqueFiltroYEnlaces() throws Exception {
        app.pestanas.Config.p(s).edit().putString("0_a7", "inicio").commit(); espera(300); View v = ventanas().get(0);
        toque(v, 5000); assertEquals(0, hechas().size()); toque(v, 7000); assertEquals(0, hechas().size());
        toque(v, 7200); assertEquals(Arrays.asList(2), hechas()); toque(v, 7400); assertEquals(1, hechas().size());
        s.ejecutar("oscuro"); assertEquals(8, ventanas().size()); s.ejecutar("calido"); assertEquals(8, ventanas().size());
        s.ejecutar("calido"); assertEquals(7, ventanas().size());
        s.ejecutar("web:https://ejemplo.com"); assertEquals("https://ejemplo.com", lanzado().getDataString());
        s.ejecutar("tel:*123#"); Intent i = lanzado(); assertEquals(Intent.ACTION_DIAL, i.getAction()); assertEquals("*123#", i.getData().getSchemeSpecificPart());
        s.ejecutar("subir"); assertEquals(1, sh.getGesturesDispatched().size()); assertEquals(5, sh.getGesturesDispatched().get(0).description().getStrokeCount());
        s.ejecutar("oscuro"); s.onUnbind(new Intent()); assertEquals(0, ventanas().size());
    }
    @Test public void selectorYNota() throws Exception {
        ControladorActivity k = Robolectric.buildActivity(ControladorActivity.class, new Intent().putExtra("i", 0)).setup().get();
        LinearLayout t = (LinearLayout) ((ViewGroup) ((ViewGroup) ((ViewGroup) k.findViewById(android.R.id.content)).getChildAt(0)).getChildAt(0)).getChildAt(1);
        assertEquals(8, t.getChildCount()); t.getChildAt(7).performClick(); espera(100); foto("categorias");
        AlertDialog d = (AlertDialog) ShadowDialog.getLatestDialog(); d.getListView().performItemClick(null, 4, 4); espera(100); foto("acciones");
        d = (AlertDialog) ShadowDialog.getLatestDialog(); d.getListView().performItemClick(null, 4, 4); espera(100);
        assertEquals("nota", app.pestanas.Config.accion(k, 0, 7));
        org.robolectric.android.controller.ActivityController<NotaActivity> n = Robolectric.buildActivity(NotaActivity.class).setup(); foto("nota");
        assertTrue(n.get().e.isFocused()); n.get().e.setText("comprar pan"); n.pause(); assertEquals("comprar pan", app.pestanas.Config.p(k).getString("nota", ""));
    }
    void evento(View v, int a, long t, float y) { v.dispatchTouchEvent(MotionEvent.obtain(0, t, a, 5, y, 0)); }
    @Test public void deslizarVolumenYBrillo() throws Exception {
        android.media.AudioManager am = (android.media.AudioManager) s.getSystemService(Context.AUDIO_SERVICE);
        am.setStreamVolume(3, 0, 0); float d = s.getResources().getDisplayMetrics().density;
        View v = ventanas().get(1);
        evento(v, 0, 0, 900); espera(600); evento(v, 2, 700, 900 - 110 * d); int medio = am.getStreamVolume(3);
        assertTrue("medio " + medio, Math.abs(medio - am.getStreamMaxVolume(3) / 2) <= 1); foto("volumen");
        evento(v, 2, 800, 900 - 400 * d); evento(v, 1, 900, 900 - 400 * d); assertEquals(am.getStreamMaxVolume(3), am.getStreamVolume(3));
        assertEquals(0, hechas().size());
        v = ventanas().get(0); evento(v, 0, 0, 900); espera(600); evento(v, 2, 700, 900 + 400 * d); evento(v, 1, 800, 900 + 400 * d);
        assertEquals(1, android.provider.Settings.System.getInt(s.getContentResolver(), "screen_brightness"));
        desliza(1, 60, 0); assertEquals(Arrays.asList(1), hechas()); // el gesto normal sigue igual
    }
    @Test public void moverConElDedo() throws Exception {
        PestanasService.actual.mover(true); espera(200); assertEquals(8, ventanas().size());
        View v = ventanas().get(0); int alto = s.pantalla().y;
        evento(v, 0, 0, 1000); evento(v, 2, 50, 1000 + alto * .2f); evento(v, 1, 90, 1000 + alto * .2f); espera(300);
        assertEquals(55, app.pestanas.Config.posicion(s, 0)); assertEquals(0, hechas().size());
        assertEquals(1, Collections.frequency(Arrays.asList(ventanas().stream().map(x -> x instanceof TextView && ((TextView) x).getText().toString().contains("LISTO")).toArray()), true));
        for (View x : ventanas()) if (x instanceof TextView && ((TextView) x).getText().toString().contains("LISTO")) x.performClick();
        espera(300); assertEquals(7, ventanas().size()); desliza(0, 60, 0); assertEquals(Arrays.asList(1), hechas());
    }
    @Test public void ocultarConTeclado() throws Exception {
        AccessibilityWindowInfo w = AccessibilityWindowInfo.obtain();
        ShadowAccessibilityWindowInfo sw = Shadow.extract(w); sw.setType(AccessibilityWindowInfo.TYPE_INPUT_METHOD); sw.setBoundsInScreen(new Rect(0, 1500, 1179, 2600));
        AccessibilityEvent e = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOWS_CHANGED);
        sh.setWindows(Arrays.asList(w)); s.onAccessibilityEvent(e); espera(200); assertEquals(View.GONE, ventanas().get(0).getVisibility());
        sh.setWindows(new ArrayList<>()); s.onAccessibilityEvent(e); espera(200); assertEquals(View.VISIBLE, ventanas().get(0).getVisibility());
        app.pestanas.Config.p(s).edit().putBoolean("teclado", false).commit(); espera(200);
        sh.setWindows(Arrays.asList(w)); s.onAccessibilityEvent(e); espera(200); assertEquals(View.VISIBLE, ventanas().get(0).getVisibility());
    }
    @Test public void copiaDeAjustes() throws Exception {
        SharedPreferences p = app.pestanas.Config.p(s);
        p.edit().putInt("2_pos", 40).putString("1_a7", "web:https://ejemplo.com").putStringSet("lanzador", new HashSet<>(Arrays.asList("com.uno"))).putString("nota", "privada").commit();
        String t = Copia.crear(s); assertFalse(t.contains("privada"));
        p.edit().clear().putString("nota", "otra").putInt("2_pos", 80).commit(); Copia.restaurar(s, t); espera(200);
        assertEquals(40, app.pestanas.Config.posicion(s, 2)); assertEquals("web:https://ejemplo.com", app.pestanas.Config.accion(s, 1, 7));
        assertTrue(app.pestanas.Config.apps(s, "lanzador").contains("com.uno")); assertEquals("otra", p.getString("nota", ""));
        for (String malo : new String[]{"hola", "{}", t.replace("\"2_pos\": 40", "\"2_pos\": \"x\"")}) {
            try { Copia.restaurar(s, malo); fail(malo); } catch (org.json.JSONException ok) {}
            assertEquals(40, app.pestanas.Config.posicion(s, 2));
        }
    }
    ViewGroup panelRaton() throws Exception { return (ViewGroup) ventanas().get(7); }
    int bandera(int k) throws Exception { return ((WindowManager.LayoutParams) ventanas().get(k).getLayoutParams()).flags & WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE; }
    RectF ultimoGesto() { RectF r = new RectF(); List<ShadowAccessibilityService.GestureDispatch> g = sh.getGesturesDispatched();
        g.get(g.size() - 1).description().getStroke(0).getPath().computeBounds(r, true); return r; }
    @Test public void ratonVirtual() throws Exception {
        s.ejecutar("raton"); espera(300); assertEquals(9, ventanas().size()); guarda(panelRaton(), "raton");
        View z = panelRaton().getChildAt(1); Point sc = s.pantalla(); WindowManager.LayoutParams f = (WindowManager.LayoutParams) ventanas().get(8).getLayoutParams();
        int x = f.x, y = f.y;
        evento(z, 0, 0, 100); evento(z, 2, 20, 200); evento(z, 1, 40, 200);
        assertEquals(x, f.x); assertEquals(y + 220, f.y, 1); assertEquals(0, sh.getGesturesDispatched().size());
        evento(z, 0, 100, 100); evento(z, 1, 140, 100); espera(100);
        assertNotEquals(0, bandera(7)); assertNotEquals(0, bandera(0)); // deja pasar el clic
        assertEquals(1, sh.getGesturesDispatched().size()); assertEquals(f.y, ultimoGesto().top, 1); assertEquals(50, sh.getGesturesDispatched().get(0).description().getStroke(0).getDuration());
        espera(400); assertEquals(0, bandera(7)); assertEquals(0, bandera(0));
        evento(z, 0, 1000, 100); espera(600); evento(z, 1, 1600, 100); espera(1200);
        assertEquals(700, sh.getGesturesDispatched().get(1).description().getStroke(0).getDuration());
        for (int k = 0; k < 9; k++) { evento(z, 0, 2000, 0); evento(z, 2, 2010, 900); evento(z, 1, 2020, 900); } assertEquals(sc.y - 1, f.y);
        ViewGroup b = (ViewGroup) panelRaton().getChildAt(2);
        for (int k = 1; k < 3; k++) { b.getChildAt(k).performClick(); espera(600); RectF r = ultimoGesto(); assertTrue(r.top > 0 && r.bottom < sc.y); assertEquals(sc.y * .3f, r.height(), 2); }
        b.getChildAt(0).performClick(); espera(100); assertEquals(Arrays.asList(1), hechas());
        ((ViewGroup) panelRaton().getChildAt(0)).getChildAt(1).performClick(); espera(100); assertEquals(7, ventanas().size());
        s.ejecutar("raton"); s.onConfigurationChanged(s.getResources().getConfiguration()); espera(300); assertEquals(7, ventanas().size());
        s.ejecutar("raton"); s.onUnbind(new Intent()); assertEquals(0, ventanas().size());
    }
    @Test public void accionesPorApp() throws Exception {
        SharedPreferences p = app.pestanas.Config.p(s);
        p.edit().putStringSet("apps_propias", new HashSet<>(Arrays.asList("com.uno"))).commit();
        ControladorActivity k = Robolectric.buildActivity(ControladorActivity.class, new Intent().putExtra("i", 0).putExtra("app", "com.uno")).setup().get();
        LinearLayout t = (LinearLayout) ((ViewGroup) ((ViewGroup) ((ViewGroup) k.findViewById(android.R.id.content)).getChildAt(0)).getChildAt(0)).getChildAt(1);
        t.getChildAt(0).performClick(); espera(100);
        ((AlertDialog) ShadowDialog.getLatestDialog()).getListView().performItemClick(null, 2, 2); espera(100); // Navegación
        ((AlertDialog) ShadowDialog.getLatestDialog()).getListView().performItemClick(null, 1, 1); espera(300); // Tecla Inicio
        larga(((ViewGroup) k.findViewById(android.R.id.content)).getChildAt(0), "porapp_controlador");
        assertEquals("inicio", app.pestanas.Config.accionEn(s, 0, 0, "com.uno")); assertEquals("atras", app.pestanas.Config.accion(s, 0, 0));
        larga(((ViewGroup) Robolectric.buildActivity(PorAppActivity.class).setup().get().findViewById(android.R.id.content)).getChildAt(0), "porapp_lista");
        larga(((ViewGroup) Robolectric.buildActivity(PorAppActivity.class, new Intent().putExtra("app", "com.uno")).setup().get().findViewById(android.R.id.content)).getChildAt(0), "porapp");
        abre("com.uno"); desliza(0, 60, 0); desliza(0, 60, -60); abre("com.dos"); desliza(0, 60, 0);
        assertEquals(Arrays.asList(2, 3, 1), hechas());
        String copia = Copia.crear(s); app.pestanas.Config.quitarApp(s, "com.uno"); espera(200);
        abre("com.uno"); desliza(0, 60, 0); assertEquals(1, (int) hechas().get(3)); assertEquals(0, app.pestanas.Config.cambios(s, "com.uno", -1));
        Copia.restaurar(s, copia); assertEquals(1, app.pestanas.Config.cambios(s, "com.uno", 0)); assertTrue(app.pestanas.Config.apps(s, "apps_propias").contains("com.uno"));
    }
    Animacion capa() throws Exception { java.lang.reflect.Field f = PestanasService.class.getDeclaredField("anim"); f.setAccessible(true); return (Animacion) f.get(s); }
    void escena(String n, int i, float haciaDp, float dyDp) throws Exception {
        View v = ventanas().get(i); float d = s.getResources().getDisplayMetrics().density; Point sc = s.pantalla();
        WindowManager.LayoutParams p = (WindowManager.LayoutParams) v.getLayoutParams(); int[] o = new int[2]; v.getLocationOnScreen(o);
        float x = i % 2 == 0 ? 10 : sc.x - 10, y = p.y + p.height / 2f, dx = (i % 2 == 0 ? 1 : -1) * haciaDp * d;
        for (float q : new float[]{0, .5f, 1}) { MotionEvent e = MotionEvent.obtain(0, 20, q == 0 ? 0 : 2, x + dx * q, y + dyDp * d * q, 0); v.dispatchTouchEvent(e); }
        espera(300); assertEquals(View.VISIBLE, capa().getVisibility()); guarda(capa(), n);
    }
    @Test public void animaciones() throws Exception {
        ShadowChoreographer.setPaused(true); ShadowChoreographer.setFrameDelay(java.time.Duration.ofMillis(16));
        espera(3000); assertEquals(View.GONE, capa().getVisibility());
        int nt = ((WindowManager.LayoutParams) capa().getLayoutParams()).flags; assertNotEquals(0, nt & WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
        app.pestanas.Config.p(s).edit().putBoolean("invisible", true).commit(); espera(200); // funciona con colores ocultos
        escena("anim1", 2, 70, -60); View v = ventanas().get(2);
        v.dispatchTouchEvent(MotionEvent.obtain(0, 60, MotionEvent.ACTION_CANCEL, 0, 0, 0)); espera(600); assertEquals(View.GONE, capa().getVisibility()); assertEquals(0, hechas().size());
        escena("anim2", 5, 170, 10); ventanas().get(5).dispatchTouchEvent(MotionEvent.obtain(0, 60, MotionEvent.ACTION_CANCEL, 0, 0, 0)); espera(600);
        s.ejecutar("ubicar"); espera(400); assertEquals(View.VISIBLE, capa().getVisibility()); guarda(capa(), "anim3"); espera(2500); assertEquals(View.GONE, capa().getVisibility());
        escena("previa", 3, 70, 60); ventanas().get(3).dispatchTouchEvent(MotionEvent.obtain(0, 60, MotionEvent.ACTION_CANCEL, 0, 0, 0)); espera(600);
        escena("previa", 2, 70, -60); View w = ventanas().get(2); int[] o = new int[2]; w.getLocationOnScreen(o); float d = s.getResources().getDisplayMetrics().density;
        w.dispatchTouchEvent(MotionEvent.obtain(0, 60, MotionEvent.ACTION_UP, 10 + 70 * d, ((WindowManager.LayoutParams) w.getLayoutParams()).y, 0)); espera(130);
        assertEquals(View.VISIBLE, capa().getVisibility()); guarda(capa(), "anim4"); espera(600); assertEquals(View.GONE, capa().getVisibility());
        s.ejecutar("ubicar"); espera(300); desliza(0, 60, 0); assertEquals(Arrays.asList(1), hechas()); assertEquals(View.GONE, capa().getVisibility());
        s.ejecutar("ubicar"); s.ejecutar("captura"); assertEquals(View.GONE, capa().getVisibility()); espera(1500);
        app.pestanas.Config.p(s).edit().putBoolean("animacion", false).commit(); espera(200);
        ventanas().get(0).dispatchTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 5, 50, 0)); assertEquals(View.GONE, capa().getVisibility());
    }
    @Test public void disenos() throws Exception {
        float d = s.getResources().getDisplayMetrics().density; int n = Estilo.TOTAL;
        Bitmap b = Bitmap.createBitmap((int) (n * 90 * d), (int) (150 * d), Bitmap.Config.ARGB_8888); Canvas c = new Canvas(b); c.drawColor(0xFF20242A);
        Set<Integer> distintos = new HashSet<>();
        for (int k = 0; k < n; k++) {
            app.pestanas.Config.p(s).edit().putInt("0_estilo", k).putInt("1_estilo", k).commit(); espera(200);
            int[][] px = new int[2][];
            for (int l = 0; l < 2; l++) { // la derecha es el reflejo de la izquierda y ninguna queda vacía
                View v = ventanas().get(l); Bitmap m = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888); v.draw(new Canvas(m));
                int llenos = 0; for (int y = 0; y < m.getHeight(); y += 2) for (int x = 0; x < m.getWidth(); x += 2) if (Color.alpha(m.getPixel(x, y)) > 40) llenos++;
                assertTrue("diseño " + k + " " + llenos, llenos > m.getWidth() * m.getHeight() / 4 / 12);
                px[l] = new int[]{llenos}; c.drawBitmap(m, (k * 90 + 8 + l * 46) * d, 15 * d, null);
                if (l == 0) { int[] t = new int[m.getWidth() * m.getHeight()]; m.getPixels(t, 0, m.getWidth(), 0, 0, m.getWidth(), m.getHeight()); distintos.add(Arrays.hashCode(t)); }
            }
            assertEquals(px[0][0], px[1][0], px[0][0] * .1 + 5); desliza(0, 60, 0); assertEquals(k + 1, hechas().size());
        }
        assertEquals(n, distintos.size());
        try (OutputStream o = new FileOutputStream(new File(carpeta(), "disenos.png"))) { b.compress(Bitmap.CompressFormat.PNG, 90, o); }
        app.pestanas.Config.p(s).edit().putInt("2_estilo", 3).commit(); String t = Copia.crear(s); app.pestanas.Config.p(s).edit().putInt("2_estilo", 99).commit();
        assertEquals(0, app.pestanas.Config.estilo(s, 2)); Copia.restaurar(s, t); assertEquals(3, app.pestanas.Config.estilo(s, 2));
    }
    View busca(View v, String texto) {
        if (v.getContentDescription() != null && v.getContentDescription().toString().startsWith(texto)) return v;
        if (v instanceof ViewGroup) for (int k = 0; k < ((ViewGroup) v).getChildCount(); k++) { View r = busca(((ViewGroup) v).getChildAt(k), texto); if (r != null) return r; }
        return null;
    }
    View hojaAbierta() throws Exception { for (View v : ventanas()) if (busca(v, "Configurar Edge") != null) return v; return null; }
    @Test public void panelDeHerramientas() throws Exception {
        android.media.AudioManager am = (android.media.AudioManager) s.getSystemService(Context.AUDIO_SERVICE); am.setStreamVolume(3, 6, 0);
        desliza(3, 60, 60); View p = hojaAbierta(); assertNotNull(p); assertEquals(app.pestanas.Config.color(s, 3), s.colorActual);
        for (String[] x : new String[][]{{"Extra oscura", "oscuro"}, {"No apagar", "despierta"}, {"Ocultar color", "colores"}, {"Vibraci", "vibracion"}, {"Giro", "girar"}}) {
            boolean antes = s.encendido(x[1]); busca(p, x[0]).performClick(); espera(400);
            assertEquals(x[0], !antes, s.encendido(x[1])); assertSame("sigue abierto", p, hojaAbierta());
            assertEquals(!antes, busca(p, x[0]).isSelected()); assertTrue(busca(p, x[0]).getContentDescription().toString().endsWith(antes ? "desactivado" : ", activado"));
        }
        s.hacer("oscuro"); guarda(p, "herramientas"); // con varias encendidas
        SeekBar b = (SeekBar) busca(p, "Brillo"); float y = b.getHeight() / 2f;
        for (int a : new int[]{0, 2, 1}) { b.dispatchTouchEvent(MotionEvent.obtain(0, 20, a, b.getWidth() * (a == 0 ? .5f : 1f), y, 0)); espera(20); }
        assertEquals(255, android.provider.Settings.System.getInt(s.getContentResolver(), "screen_brightness"));
        busca(p, "Nota").performClick(); espera(300); assertNull(hojaAbierta());
        for (int c : app.pestanas.Config.COLORES) { int t = Ui.encima(c); double l1 = Color.luminance(c) + .05, l2 = Color.luminance(t) + .05; assertTrue(Integer.toHexString(c), Math.max(l1, l2) / Math.min(l1, l2) >= 3); }
    }
    @Test public void idiomas() throws Exception {
        List<Integer> ids = new ArrayList<>(); List<String> nombres = new ArrayList<>();
        for (java.lang.reflect.Field f : R.string.class.getFields()) if (!f.getName().equals("app_name")) { ids.add(f.getInt(null)); nombres.add(f.getName()); }
        assertTrue(ids.size() > 230);
        android.text.TextPaint tp = new android.text.TextPaint(); float d = s.getResources().getDisplayMetrics().density; tp.setTextSize(12 * d);
        StringBuilder largos = new StringBuilder(); Set<String> inicios = new HashSet<>();
        for (String l : T.IDIOMAS) {
            app.pestanas.Config.p(s).edit().putString("idioma", l).commit();
            for (int k = 0; k < ids.size(); k++) {
                String t = T.s(s, ids.get(k)); assertFalse(nombres.get(k), t.trim().isEmpty());
                for (String m : new String[]{"%1$s", "%1$d"}) assertEquals(l + nombres.get(k), s.getString(ids.get(k)).contains(m), t.contains(m));
                if (nombres.get(k).startsWith("f_") && tp.measureText(t) > 76 * d) largos.append(l).append(' ').append(t).append(" | ");
            }
            for (String[] a : app.pestanas.Config.ACCIONES) assertFalse(app.pestanas.Config.nombre(s, a[0]).isEmpty());
            for (String c : app.pestanas.Config.CATEGORIAS) assertFalse(T.de(s, c).isEmpty());
            for (int g = 0; g < Gesto.RANURAS; g++) T.de(s, "g_" + g);
            for (int e = 0; e < Estilo.TOTAL; e++) T.de(s, "e_" + e);
            inicios.add(T.s(s, R.string.b_inicio));
        }
        assertEquals("no caben", "", largos.toString()); assertEquals(4, inicios.size());
        app.pestanas.Config.p(s).edit().putString("idioma", "en").commit(); espera(300);
        larga(((ViewGroup) Robolectric.buildActivity(MainActivity.class).setup().get().findViewById(android.R.id.content)).getChildAt(0), "en_principal");
        larga(((ViewGroup) Robolectric.buildActivity(ControladorActivity.class, new Intent().putExtra("i", 5)).setup().get().findViewById(android.R.id.content)).getChildAt(0), "en_gestos");
        s.ejecutar("herramientas"); espera(500); View h = null; for (View v : ventanas()) if (busca(v, "EdgeFlick settings") != null) h = v;
        assertNotNull(h); assertNotNull(busca(h, "Extra dim, off")); guarda(h, "en_herramientas");
        for (String l : new String[]{"es", "en", "pt", "fr"}) { // la marca anterior ya no aparece
            app.pestanas.Config.p(s).edit().putString("idioma", l).commit();
            for (int k = 0; k < ids.size(); k++) if (!l.equals("es") || !nombres.get(k).matches("cat_pest|activadas")) assertFalse(l + nombres.get(k), T.s(s, ids.get(k)).contains("Pestañas"));
        }
        assertEquals("EdgeFlick", s.getString(R.string.app_name));
        app.pestanas.Config.p(s).edit().putString("idioma", "xx").commit(); assertEquals("Inicio", T.s(s, R.string.b_inicio)); // desconocido: el del teléfono
    }
    @Test @org.robolectric.annotation.Config(qualifiers = "de") public void idiomaDeRespaldo() { assertEquals("Home", T.s(s, R.string.b_inicio)); }
    @Test public void recorte() throws Exception {
        Bitmap b = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888); b.eraseColor(0xFF2255AA);
        Paneles.Recorte r = new Paneles.Recorte(s, b); r.layout(0, 0, 1080, 2400); assertNull(r.recortar());
        r.dispatchTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 100, 200, 0));
        r.dispatchTouchEvent(MotionEvent.obtain(0, 9, MotionEvent.ACTION_MOVE, 600, 900, 0));
        Bitmap o = r.recortar(); assertEquals(500, o.getWidth()); assertEquals(700, o.getHeight());
        new Paneles(s, (WindowManager) s.getSystemService(Context.WINDOW_SERVICE)).recorte(b); foto("recorte");
    }
    @Test public void pantallas() throws Exception {
        MainActivity m = Robolectric.buildActivity(MainActivity.class).setup().get(); espera(100); foto("principal");
        View c = ((ViewGroup) m.findViewById(android.R.id.content)).getChildAt(0);
        larga(c, "principal_larga");
        ControladorActivity k = Robolectric.buildActivity(ControladorActivity.class, new Intent().putExtra("i", 5)).setup().get();
        larga(((ViewGroup) k.findViewById(android.R.id.content)).getChildAt(0), "controlador");
        AppsActivity a = Robolectric.buildActivity(AppsActivity.class, new Intent().putExtra("clave", "lanzador")).setup().get(); espera(100);
        ListView l = (ListView) ((ViewGroup) ((ViewGroup) a.findViewById(android.R.id.content)).getChildAt(0)).getChildAt(1);
        assertEquals(3, l.getCount()); l.performItemClick(null, 1, 1);
        assertEquals(1, app.pestanas.Config.apps(a, "lanzador").size()); foto("apps");
    }
    void larga(View c, String n) throws Exception {
        View h = ((ViewGroup) c).getChildAt(0);
        h.measure(View.MeasureSpec.makeMeasureSpec(1179, View.MeasureSpec.EXACTLY), 0); h.layout(0, 0, h.getMeasuredWidth(), h.getMeasuredHeight());
        guarda(h, n);
    }
    void foto(String n) throws Exception { espera(500); List<View> v = ventanas(); guarda(v.get(v.size() - 1), n); }
    File carpeta() { File f = new File(System.getProperty("fotos", "fotos")); f.mkdirs(); return f; }
    void guarda(View v, String n) throws Exception {
        if (v.getWidth() == 0) { System.out.println("sin tamaño " + n); return; }
        Bitmap b = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b); c.drawColor(Color.BLACK); v.draw(c);
        try (OutputStream o = new FileOutputStream(new File(carpeta(), n + ".png"))) { b.compress(Bitmap.CompressFormat.PNG, 90, o); }
    }
}
