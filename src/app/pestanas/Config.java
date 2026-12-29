package app.pestanas;

import android.content.*;
import android.content.pm.*;
import java.util.*;

final class Config {
    static final int TOTAL = 6; // pares = izquierda, impares = derecha
    static final int[] COLORES = {0xFF3E8A9E, 0xFF9A4FA0, 0xFF4B9E4B, 0xFF3D7BFF, 0xFFE08A2C, 0xFFD64545, 0xFFBBBBBB};

    /** Id y categoría. El nombre está en los textos como a_ + id. */
    static final String[][] ACCIONES = {
        {"nada", ""},
        {"atras", "cat_nav"},
        {"inicio", "cat_nav"},
        {"recientes", "cat_nav"},
        {"tareas", "cat_nav"},
        {"anterior", "cat_nav"},
        {"dividir", "cat_nav"},
        {"flotante", "cat_nav"},
        {"subir", "cat_nav"},
        {"bajar", "cat_nav"},
        {"notificaciones", "cat_nav"},
        {"ajustes_rapidos", "cat_nav"},
        {"apagar", "cat_pantalla"},
        {"captura", "cat_pantalla"},
        {"seleccion", "cat_pantalla"},
        {"brillo_mas", "cat_pantalla"},
        {"brillo_menos", "cat_pantalla"},
        {"oscuro", "cat_pantalla"},
        {"calido", "cat_pantalla"},
        {"girar", "cat_pantalla"},
        {"despierta", "cat_pantalla"},
        {"vol_mas", "cat_sonido"},
        {"vol_menos", "cat_sonido"},
        {"panel_vol", "cat_sonido"},
        {"silenciar", "cat_sonido"},
        {"vibracion", "cat_sonido"},
        {"pausa", "cat_sonido"},
        {"siguiente", "cat_sonido"},
        {"cancion_anterior", "cat_sonido"},
        {"llamada", "cat_sonido"},
        {"lanzador", "cat_herr"},
        {"herramientas", "cat_herr"},
        {"raton", "cat_herr"},
        {"linterna", "cat_herr"},
        {"nota", "cat_herr"},
        {"asistente", "cat_herr"},
        {"buscar", "cat_herr"},
        {"camara", "cat_herr"},
        {"video", "cat_herr"},
        {"calculadora", "cat_herr"},
        {"alarmas", "cat_herr"},
        {"temporizador", "cat_herr"},
        {"calendario", "cat_herr"},
        {"internet", "cat_ajustes"},
        {"bluetooth", "cat_ajustes"},
        {"bateria", "cat_ajustes"},
        {"ajustes", "cat_ajustes"},
        {"info_app", "cat_ajustes"},
        {"menu_apagado", "cat_ajustes"},
        {"colores", "cat_pest"},
        {"ubicar", "cat_pest"},
        {"mover", "cat_pest"},
        {"desliz_volumen", ""},
        {"desliz_brillo", ""},
        {"pausar", "cat_pest"},
        {"configurar", "cat_pest"},
    };
    static final String[] CATEGORIAS = {"cat_nav", "cat_pantalla", "cat_sonido", "cat_herr", "cat_ajustes", "cat_pest"};

    // Recto, arriba, abajo, y los tres largos.
    private static final String[][] INICIAL = {
        {"atras", "recientes", "recientes", "nada", "nada", "nada"},
        {"atras", "recientes", "atras", "nada", "nada", "nada"},
        {"flotante", "linterna", "captura", "nada", "nada", "nada"},
        {"lanzador", "seleccion", "herramientas", "nada", "nada", "nada"},
        {"tareas", "apagar", "dividir", "nada", "nada", "nada"},
        {"tareas", "herramientas", "asistente", "linterna", "nada", "nada"}};
    private static final int[] POS = {35, 52, 69};

    static SharedPreferences p(Context c) { return c.getSharedPreferences("config", Context.MODE_PRIVATE); }

    static boolean activo(Context c) { return p(c).getBoolean("activo", true); }
    static boolean invisible(Context c) { return p(c).getBoolean("invisible", false); }
    static void alternarColores(Context c) { p(c).edit().putBoolean("invisible", !invisible(c)).apply(); }
    static boolean encendida(Context c, int i) { return p(c).getBoolean(i + "_on", true); }
    static int posicion(Context c, int i) { return p(c).getInt(i + "_pos", POS[i / 2]); }
    static int alto(Context c, int i) { return p(c).getInt(i + "_alto", 120); }
    static int ancho(Context c, int i) { return p(c).getInt(i + "_ancho", 16); }
    static int opacidad(Context c, int i) { return p(c).getInt(i + "_op", 75); }
    static int estilo(Context c, int i) {
        int e = p(c).getInt(i + "_estilo", 0);
        return e < 0 || e >= Estilo.TOTAL ? 0 : e;
    }
    static int color(Context c, int i) { return p(c).getInt(i + "_color", COLORES[i / 2]); }
    static String accion(Context c, int i, int ranura) { return p(c).getString(i + "_a" + ranura, inicial(i, ranura)); }
    static String claveApp(int i, int ranura, String pk) { return i + "_a" + ranura + "@" + pk; }
    /** La acción propia de esa app o, si no tiene, la general. */
    static String accionEn(Context c, int i, int ranura, String pk) {
        String propia = p(c).getString(claveApp(i, ranura, pk), null);
        return propia != null ? propia : accion(c, i, ranura);
    }
    /** Gestos propios de una app en un controlador, o en todos con i = -1. */
    static int cambios(Context c, String pk, int i) {
        int n = 0;
        for (int k = 0; k < TOTAL; k++) for (int r = 0; r < Gesto.RANURAS; r++)
            if ((i < 0 || i == k) && p(c).contains(claveApp(k, r, pk))) n++;
        return n;
    }
    static void quitarApp(Context c, String pk) {
        Set<String> s = apps(c, "apps_propias");
        s.remove(pk);
        SharedPreferences.Editor e = p(c).edit().putStringSet("apps_propias", new HashSet<>(s));
        for (int k = 0; k < TOTAL; k++) for (int r = 0; r < Gesto.RANURAS; r++) e.remove(claveApp(k, r, pk));
        e.apply();
    }
    static String nombreApp(Context c, String pk) {
        try {
            PackageManager pm = c.getPackageManager();
            return pm.getApplicationInfo(pk, 0).loadLabel(pm).toString();
        } catch (PackageManager.NameNotFoundException e) { return T.s(c, R.string.no_instalada, pk); }
    }
    private static String inicial(int i, int ranura) {
        if (ranura < 6) return INICIAL[i][ranura];
        if (ranura == Gesto.PULSADO && i < 2) return i == 0 ? "desliz_brillo" : "desliz_volumen";
        return "nada";
    }
    static Set<String> apps(Context c, String clave) {
        return new TreeSet<String>(p(c).getStringSet(clave, Collections.<String>emptySet()));
    }
    static String titulo(Context c, int i) { return T.s(c, i % 2 == 0 ? R.string.izquierdo : R.string.derecho); }

    static String nombre(Context c, String accion) {
        if (accion.startsWith("app:")) {
            try {
                PackageManager pm = c.getPackageManager();
                return T.s(c, R.string.abrir_x, pm.getApplicationInfo(accion.substring(4), 0).loadLabel(pm));
            } catch (PackageManager.NameNotFoundException e) { return T.s(c, R.string.desinstalada); }
        }
        if (accion.startsWith("web:")) return T.s(c, R.string.abrir_x, accion.substring(4).replaceFirst("^https?://", ""));
        if (accion.startsWith("tel:")) return T.s(c, R.string.llamar_x, accion.substring(4));
        for (String[] a : ACCIONES) if (a[0].equals(accion)) return T.de(c, "a_" + accion);
        return T.s(c, R.string.a_nada);
    }

    static String resumen(Context c, int i) {
        StringBuilder s = new StringBuilder();
        for (int r = 0; r < Gesto.RANURAS; r++) {
            String a = accion(c, i, r);
            if (a.equals("nada")) continue;
            if (s.length() > 0) s.append(", ");
            s.append(nombre(c, a));
        }
        return s.length() == 0 ? T.s(c, R.string.sin_acciones) : s.toString();
    }

    /** Apps con icono en el lanzador, una por paquete y en orden alfabético. */
    static List<ResolveInfo> instaladas(Context c) {
        final PackageManager pm = c.getPackageManager();
        List<ResolveInfo> salida = new ArrayList<>();
        final Map<String, String> nombres = new HashMap<>();
        for (ResolveInfo r : pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)) {
            String pk = r.activityInfo.packageName;
            if (nombres.containsKey(pk) || pk.equals(c.getPackageName())) continue;
            nombres.put(pk, r.activityInfo.applicationInfo.loadLabel(pm).toString());
            salida.add(r);
        }
        final java.text.Collator orden = java.text.Collator.getInstance();
        Collections.sort(salida, new Comparator<ResolveInfo>() {
            public int compare(ResolveInfo a, ResolveInfo b) {
                return orden.compare(nombres.get(a.activityInfo.packageName), nombres.get(b.activityInfo.packageName));
            }
        });
        return salida;
    }
    private Config() {}
}
