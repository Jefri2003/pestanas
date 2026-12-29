package app.pestanas;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.*;

public class MainActivity extends Activity {
    @Override protected void onResume() { super.onResume(); pintar(); }
    // Al cerrar la barra de ajustes rápidos, los interruptores pueden haber cambiado.
    @Override public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); if (f) pintar(); }

    boolean servicioActivo() {
        String s = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (s == null) return false;
        ComponentName yo = new ComponentName(this, PestanasService.class);
        for (String x : s.split(":")) if (yo.equals(ComponentName.unflattenFromString(x))) return true;
        return false;
    }

    private void abrir(Intent i) {
        try { startActivity(i); }
        catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(this, "Este teléfono no tiene esa pantalla de ajustes", Toast.LENGTH_LONG).show();
        }
    }
    private View.OnClickListener ir(final Intent i) {
        return new View.OnClickListener() { public void onClick(View v) { abrir(i); } };
    }

    private void pintar() {
        LinearLayout pag = Ui.pagina(this, "Pestañas");
        Intent ficha = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()));
        LinearLayout t = Ui.tarjeta(pag);
        if (!servicioActivo()) {
            t.setBackground(Ui.fondo(this, 0xFF16324A, 22));
            Ui.alTocar(Ui.fila(t, "1. Activar el servicio",
                "Toca aquí, entra en Apps descargadas y activa Pestañas"), ir(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
            Ui.alTocar(Ui.fila(t, "¿Sale «Ajuste restringido»?",
                "Toca aquí, abre el menú ⋮ y elige Permitir ajustes restringidos. Luego repite el paso 1"), ir(ficha));
        } else {
            Ui.interruptor(Ui.fila(t, "Pestañas activadas", null), "activo", true, "Pestañas activadas");
        }
        t = Ui.tarjeta(pag);
        Ui.interruptor(Ui.fila(t, "Ocultar colores", "Las pestañas siguen funcionando, pero no se ven"), "invisible", false, "Ocultar colores");
        Ui.interruptor(Ui.fila(t, "Ocultar al escribir", "Quita las pestañas mientras el teclado está abierto"), "teclado", true, "Ocultar al escribir");
        Ui.interruptor(Ui.fila(t, "Animación al tocar", "Una onda de color sigue tu dedo y muestra qué se activa"), "animacion", true, "Animación al tocar");
        Ui.alTocar(Ui.fila(t, "Mostrar dónde están", "Ilumina todas las pestañas por un momento"), new View.OnClickListener() {
            public void onClick(View v) {
                if (PestanasService.actual != null) PestanasService.actual.ubicar();
                else Toast.makeText(MainActivity.this, "Primero activa el servicio", Toast.LENGTH_SHORT).show();
            }
        });
        Ui.alTocar(Ui.fila(t, "Mover pestañas con el dedo", "Arrástralas arriba o abajo y toca Listo"), new View.OnClickListener() {
            public void onClick(View v) {
                if (PestanasService.actual != null) PestanasService.actual.mover(true);
                else Toast.makeText(MainActivity.this, "Primero activa el servicio", Toast.LENGTH_SHORT).show();
            }
        });
        for (int par = 0; par < 3; par++) {
            t = Ui.tarjeta(pag);
            for (int k = 0; k < 2; k++) {
                final int i = par * 2 + k;
                LinearLayout f = Ui.fila(t, Config.titulo(i), Config.resumen(this, i));
                View punto = new View(this);
                punto.setBackground(Ui.fondo(this, Config.color(this, i), 12));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 24), Ui.dp(this, 24));
                lp.leftMargin = Ui.dp(this, 10);
                f.addView(punto, lp);
                Ui.interruptor(f, i + "_on", true, Config.titulo(i) + " " + (par + 1));
                Ui.alTocar(f, ir(new Intent(this, ControladorActivity.class).putExtra("i", i)));
            }
        }
        t = Ui.tarjeta(pag);
        Ui.alTocar(Ui.fila(t, "Apps del iniciador rápido", cuantas("lanzador")),
            ir(new Intent(this, AppsActivity.class).putExtra("clave", "lanzador")));
        int propias = Config.apps(this, "apps_propias").size();
        Ui.alTocar(Ui.fila(t, "Acciones por app", propias == 0 ? "Gestos distintos en la app que elijas" : propias == 1 ? "1 app" : propias + " apps"),
            ir(new Intent(this, PorAppActivity.class)));
        Ui.alTocar(Ui.fila(t, "Excepciones: ocultar en estas apps", cuantas("excepciones")),
            ir(new Intent(this, AppsActivity.class).putExtra("clave", "excepciones")));
        Ui.interruptor(Ui.fila(t, "Vibrar al deslizar", null), "vibrar", true, "Vibrar al deslizar");
        Ui.interruptor(Ui.fila(t, "Mostrar nombre de la acción", null), "pista", true, "Mostrar nombre de la acción");
        Ui.interruptor(Ui.fila(t, "Ocultar en horizontal", null), "horizontal", false, "Ocultar en horizontal");
        Ui.deslizador(t, "Recorrido del gesto largo", "largo", 70, 220, Config.p(this).getInt("largo", 130), " dp");
        Ui.deslizador(t, "Velocidad del ratón", "raton_vel", 10, 45, Config.p(this).getInt("raton_vel", 22), "");

        t = Ui.tarjeta(pag);
        Ui.alTocar(Ui.fila(t, "Guardar copia de los ajustes", "Crea un archivo que puedes enviar a otro teléfono"), new View.OnClickListener() {
            public void onClick(View v) { pedir(Intent.ACTION_CREATE_DOCUMENT, 1); }
        });
        Ui.alTocar(Ui.fila(t, "Restaurar una copia", "Reemplaza los ajustes de este teléfono"), new View.OnClickListener() {
            public void onClick(View v) { pedir(Intent.ACTION_OPEN_DOCUMENT, 2); }
        });

        t = Ui.tarjeta(pag);
        Ui.fila(t, "Ajustes para Redmi", "Sin esto, el sistema puede cerrar las pestañas");
        Ui.alTocar(Ui.fila(t, "Permisos y batería",
            "Activa Inicio automático, pon la batería Sin restricciones y, en Otros permisos, permite abrir ventanas en segundo plano"), ir(ficha));
        Ui.alTocar(Ui.fila(t, "Permiso para cambiar el brillo", "Solo para Herramientas rápidas"),
            ir(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + getPackageName()))));
    }
    private void pedir(String accion, int codigo) {
        Intent i = new Intent(accion).addCategory(Intent.CATEGORY_OPENABLE);
        if (codigo == 1) i.setType("application/json").putExtra(Intent.EXTRA_TITLE, "pestanas-ajustes.json");
        else i.setType("*/*"); // al enviarlo por mensajería puede cambiar de tipo
        try { startActivityForResult(i, codigo); }
        catch (ActivityNotFoundException e) { aviso("Este teléfono no tiene explorador de archivos"); }
    }
    private void aviso(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    @Override protected void onActivityResult(int codigo, int r, Intent d) {
        if (r != RESULT_OK || d == null || d.getData() == null) return;
        final Uri u = d.getData();
        if (codigo == 1) {
            try (OutputStream o = getContentResolver().openOutputStream(u, "wt")) {
                if (o == null) throw new IOException();
                o.write(Copia.crear(this).getBytes("UTF-8"));
                aviso("Copia guardada");
            } catch (IOException | org.json.JSONException | SecurityException e) { aviso("No se pudo guardar la copia"); }
            return;
        }
        new AlertDialog.Builder(this).setTitle("¿Restaurar esta copia?")
            .setMessage("Se reemplazarán los ajustes de este teléfono.")
            .setNegativeButton("Cancelar", null).setPositiveButton("Restaurar", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface x, int k) { restaurar(u); }
            }).show();
    }
    private void restaurar(Uri u) {
        try (InputStream in = getContentResolver().openInputStream(u)) {
            if (in == null) throw new IOException();
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[8192];
            for (int n; (n = in.read(b)) > 0; ) {
                o.write(b, 0, n);
                if (o.size() > 1 << 20) throw new IOException("demasiado grande");
            }
            Copia.restaurar(this, o.toString("UTF-8"));
            aviso("Ajustes restaurados");
            pintar();
        } catch (IOException | org.json.JSONException | SecurityException e) { aviso("Ese archivo no es una copia de Pestañas"); }
    }
    private String cuantas(String clave) {
        int n = Config.apps(this, clave).size();
        return n == 0 ? "Ninguna elegida" : n == 1 ? "1 app" : n + " apps";
    }
}
