package app.pestanas;

import android.content.*;
import android.content.pm.*;
import java.util.*;

final class Config {
    static final int TOTAL = 6; // pares = izquierda, impares = derecha
    static final int[] COLORES = {0xFF3E8A9E, 0xFF9A4FA0, 0xFF4B9E4B, 0xFF3D7BFF, 0xFFE08A2C, 0xFFD64545, 0xFFBBBBBB};

    /** Id, nombre y categoría. */
    static final String[][] ACCIONES = {
        {"nada", "Ninguna", ""},
        {"atras", "Tecla Atrás", "Navegación"},
        {"inicio", "Tecla Inicio", "Navegación"},
        {"recientes", "Tecla Recientes", "Navegación"},
        {"tareas", "Conmutador de tareas", "Navegación"},
        {"anterior", "App anterior", "Navegación"},
        {"dividir", "Vista pantalla dividida", "Navegación"},
        {"flotante", "Botones de navegación flotantes", "Navegación"},
        {"subir", "Subir al inicio de la página", "Navegación"},
        {"bajar", "Bajar por la página", "Navegación"},
        {"notificaciones", "Abrir notificaciones", "Navegación"},
        {"ajustes_rapidos", "Abrir ajustes rápidos", "Navegación"},
        {"apagar", "Pantalla apagada", "Pantalla"},
        {"captura", "Captura de pantalla", "Pantalla"},
        {"seleccion", "Selección inteligente (recorte)", "Pantalla"},
        {"brillo_mas", "Subir brillo", "Pantalla"},
        {"brillo_menos", "Bajar brillo", "Pantalla"},
        {"oscuro", "Pantalla extra oscura", "Pantalla"},
        {"calido", "Filtro cálido para leer", "Pantalla"},
        {"girar", "Giro automático", "Pantalla"},
        {"despierta", "Mantener pantalla encendida", "Pantalla"},
        {"vol_mas", "Subir volumen", "Sonido, música y llamadas"},
        {"vol_menos", "Bajar volumen", "Sonido, música y llamadas"},
        {"panel_vol", "Mostrar barra de volumen", "Sonido, música y llamadas"},
        {"silenciar", "Silenciar multimedia", "Sonido, música y llamadas"},
        {"vibracion", "Modo vibración o sonido", "Sonido, música y llamadas"},
        {"pausa", "Música: reproducir o pausar", "Sonido, música y llamadas"},
        {"siguiente", "Música: siguiente", "Sonido, música y llamadas"},
        {"cancion_anterior", "Música: anterior", "Sonido, música y llamadas"},
        {"llamada", "Contestar o colgar", "Sonido, música y llamadas"},
        {"lanzador", "Iniciador rápido", "Herramientas"},
        {"herramientas", "Herramientas rápidas", "Herramientas"},
        {"raton", "Ratón virtual", "Herramientas"},
        {"linterna", "Linterna", "Herramientas"},
        {"nota", "Nota rápida", "Herramientas"},
        {"asistente", "Aplicación de asistencia", "Herramientas"},
        {"buscar", "Buscar en internet", "Herramientas"},
        {"camara", "Abrir cámara", "Herramientas"},
        {"video", "Grabar video", "Herramientas"},
        {"calculadora", "Calculadora", "Herramientas"},
        {"alarmas", "Alarmas", "Herramientas"},
        {"temporizador", "Temporizador", "Herramientas"},
        {"calendario", "Calendario", "Herramientas"},
        {"internet", "Wi-Fi y datos", "Ajustes del teléfono"},
        {"bluetooth", "Bluetooth", "Ajustes del teléfono"},
        {"bateria", "Batería", "Ajustes del teléfono"},
        {"ajustes", "Ajustes", "Ajustes del teléfono"},
        {"info_app", "Información de la app abierta", "Ajustes del teléfono"},
        {"menu_apagado", "Menú de apagado", "Ajustes del teléfono"},
        {"colores", "Ocultar o mostrar colores", "Pestañas"},
        {"ubicar", "Mostrar dónde están las pestañas", "Pestañas"},
        {"mover", "Mover pestañas con el dedo", "Pestañas"},
        {"desliz_volumen", "Deslizar para ajustar el volumen", "Al mantener"},
        {"desliz_brillo", "Deslizar para ajustar el brillo", "Al mantener"},
        {"pausar", "Quitar pestañas 10 segundos", "Pestañas"},
        {"configurar", "Configurar Pestañas", "Pestañas"},
    };
    static final String[] CATEGORIAS = {"Navegación", "Pantalla", "Sonido, música y llamadas", "Herramientas", "Ajustes del teléfono", "Pestañas"};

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
        return e < 0 || e >= Estilo.NOMBRES.length ? 0 : e;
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
        } catch (PackageManager.NameNotFoundException e) { return pk + " (no instalada)"; }
    }
    private static String inicial(int i, int ranura) {
        if (ranura < 6) return INICIAL[i][ranura];
        if (ranura == Gesto.PULSADO && i < 2) return i == 0 ? "desliz_brillo" : "desliz_volumen";
        return "nada";
    }
    static Set<String> apps(Context c, String clave) {
        return new TreeSet<String>(p(c).getStringSet(clave, Collections.<String>emptySet()));
    }
    static String titulo(int i) { return i % 2 == 0 ? "Controlador izquierdo" : "Controlador derecho"; }

    static String nombre(Context c, String accion) {
        if (accion.startsWith("app:")) {
            try {
                PackageManager pm = c.getPackageManager();
                return "Abrir " + pm.getApplicationInfo(accion.substring(4), 0).loadLabel(pm);
            } catch (PackageManager.NameNotFoundException e) { return "App desinstalada"; }
        }
        if (accion.startsWith("web:")) return "Abrir " + accion.substring(4).replaceFirst("^https?://", "");
        if (accion.startsWith("tel:")) return "Llamar a " + accion.substring(4);
        for (String[] a : ACCIONES) if (a[0].equals(accion)) return a[1];
        return "Ninguna";
    }

    static String resumen(Context c, int i) {
        StringBuilder s = new StringBuilder();
        for (int r = 0; r < Gesto.RANURAS; r++) {
            String a = accion(c, i, r);
            if (a.equals("nada")) continue;
            if (s.length() > 0) s.append(", ");
            s.append(nombre(c, a));
        }
        return s.length() == 0 ? "Sin acciones" : s.toString();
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
