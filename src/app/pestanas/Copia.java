package app.pestanas;

import android.content.*;
import java.util.*;
import org.json.*;

/** Convierte los ajustes a texto y de vuelta. La nota personal no se incluye. */
final class Copia {
    static String crear(Context c) throws JSONException {
        JSONObject o = new JSONObject();
        for (Map.Entry<String, ?> e : Config.p(c).getAll().entrySet()) {
            if (e.getKey().equals("nota")) continue;
            o.put(e.getKey(), e.getValue() instanceof Set ? new JSONArray((Set<?>) e.getValue()) : e.getValue());
        }
        // Se escriben también los valores de fábrica para que la copia sea completa.
        for (int i = 0; i < Config.TOTAL; i++) {
            o.put(i + "_on", Config.encendida(c, i)); o.put(i + "_pos", Config.posicion(c, i));
            o.put(i + "_alto", Config.alto(c, i)); o.put(i + "_ancho", Config.ancho(c, i));
            o.put(i + "_op", Config.opacidad(c, i)); o.put(i + "_estilo", Config.estilo(c, i)); o.put(i + "_color", Config.color(c, i));
            for (int r = 0; r < Gesto.RANURAS; r++) o.put(i + "_a" + r, Config.accion(c, i, r));
        }
        return new JSONObject().put("pestanas", 1).put("ajustes", o).toString(1);
    }

    /** Valida todo antes de tocar nada; si algo no cuadra lanza JSONException y no cambia los ajustes. */
    static void restaurar(Context c, String texto) throws JSONException {
        JSONObject raiz = new JSONObject(texto);
        if (raiz.getInt("pestanas") != 1) throw new JSONException("versión");
        JSONObject o = raiz.getJSONObject("ajustes");
        SharedPreferences.Editor ed = Config.p(c).edit().clear();
        ed.putString("nota", Config.p(c).getString("nota", ""));
        for (Iterator<String> it = o.keys(); it.hasNext(); ) {
            String k = it.next();
            if (k.matches("[0-5]_on|activo|vibrar|pista|horizontal|invisible|teclado|animacion")) ed.putBoolean(k, o.getBoolean(k));
            else if (k.matches("[0-5]_pos")) ed.putInt(k, rango(o, k, 5, 95));
            else if (k.matches("[0-5]_alto")) ed.putInt(k, rango(o, k, 50, 300));
            else if (k.matches("[0-5]_ancho")) ed.putInt(k, rango(o, k, 8, 40));
            else if (k.matches("[0-5]_op")) ed.putInt(k, rango(o, k, 0, 100));
            else if (k.matches("[0-5]_estilo")) ed.putInt(k, rango(o, k, 0, Estilo.TOTAL - 1));
            else if (k.equals("largo")) ed.putInt(k, rango(o, k, 70, 220));
            else if (k.equals("idioma")) ed.putString(k, o.getString(k)); // T descarta los que no conoce
            else if (k.equals("raton_vel")) ed.putInt(k, rango(o, k, 10, 45));
            else if (k.matches("[0-5]_color")) ed.putInt(k, o.getInt(k) | 0xFF000000);
            else if (k.matches("[0-5]_a[0-7](@[A-Za-z0-9_.]+)?")) ed.putString(k, accion(o.getString(k)));
            else if (k.equals("lanzador") || k.equals("apps_propias") || k.equals("excepciones")) {
                JSONArray a = o.getJSONArray(k);
                Set<String> s = new HashSet<>();
                for (int n = 0; n < a.length(); n++) s.add(a.getString(n));
                ed.putStringSet(k, s);
            }
        }
        ed.apply();
    }
    private static int rango(JSONObject o, String k, int min, int max) throws JSONException {
        return Math.max(min, Math.min(max, o.getInt(k)));
    }
    private static String accion(String a) {
        if (a.startsWith("app:") || a.startsWith("tel:") || a.matches("(?i)web:https?://.*")) return a;
        for (String[] x : Config.ACCIONES) if (x[0].equals(a)) return a;
        return "nada";
    }
    private Copia() {}
}
