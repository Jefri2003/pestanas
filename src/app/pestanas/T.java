package app.pestanas;

import android.content.Context;
import android.content.res.Configuration;
import java.util.Locale;

/** Textos en el idioma elegido en la app o, si no hay ninguno, en el del teléfono. */
final class T {
    static final String[] IDIOMAS = {"", "es", "en", "pt", "fr"};
    static final String[] NOMBRES = {null, "Español", "English", "Português", "Français"};
    private static Context elegido;
    private static String etiqueta = "";

    static String idioma(Context c) {
        String i = Config.p(c).getString("idioma", "");
        for (String x : IDIOMAS) if (x.equals(i)) return i;
        return "";
    }
    private static Context en(Context c) {
        String i = idioma(c);
        if (i.isEmpty()) return c;
        if (elegido == null || !i.equals(etiqueta)) {
            Configuration k = new Configuration();
            k.setLocale(new Locale(i));
            elegido = c.getApplicationContext().createConfigurationContext(k);
            etiqueta = i;
        }
        return elegido;
    }
    static String s(Context c, int id, Object... datos) {
        return datos.length == 0 ? en(c).getString(id) : en(c).getString(id, datos);
    }
    /** Texto cuyo nombre se arma con un identificador, como "a_" + acción. */
    static String de(Context c, String nombre) { return s(c, c.getResources().getIdentifier(nombre, "string", c.getPackageName())); }
    private T() {}
}
