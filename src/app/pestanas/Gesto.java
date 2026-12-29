package app.pestanas;

/** Convierte un deslizamiento en una de las 6 ranuras de una pestaña. Sin dependencias de Android. */
final class Gesto {
    static final int NINGUNO = -1, RECTO = 0, ARRIBA = 1, ABAJO = 2;
    /** Las ranuras 3, 4 y 5 son las mismas direcciones con recorrido largo. */
    static final int LARGO = 3;
    static final String[] NOMBRES = {
        "Recto", "Diagonal hacia arriba", "Diagonal hacia abajo",
        "Recto largo", "Diagonal arriba largo", "Diagonal abajo largo", "Mantener pulsado", "Tocar dos veces"};
    static final int PULSADO = 6, DOBLE = 7, RANURAS = 8;

    /** hacia = avance hacia el centro de la pantalla; dy positivo = hacia abajo. */
    static int clasificar(float hacia, float dy, float minimo, float largo) {
        double d = Math.hypot(hacia, dy);
        if (hacia <= 0 || d < minimo) return NINGUNO;
        double ang = Math.toDegrees(Math.atan2(dy, hacia));
        int dir = ang < -27 ? ARRIBA : ang > 27 ? ABAJO : RECTO;
        return d >= largo ? dir + LARGO : dir;
    }
    private Gesto() {}
}
