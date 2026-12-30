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
    private String tx(int id, Object... datos) { return T.s(this, id, datos); }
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
            Toast.makeText(this, tx(R.string.sin_pantalla), Toast.LENGTH_LONG).show();
        }
    }
    private View.OnClickListener ir(final Intent i) {
        return new View.OnClickListener() { public void onClick(View v) { abrir(i); } };
    }

    private void pintar() {
        LinearLayout pag = Ui.pagina(this, tx(R.string.app_name));
        Intent ficha = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()));
        LinearLayout t = Ui.tarjeta(pag);
        if (!servicioActivo()) {
            t.setBackground(Ui.fondo(this, 0xFF16324A, 22));
            Ui.alTocar(Ui.fila(t, tx(R.string.paso1),
                tx(R.string.paso1_d)), ir(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
            Ui.alTocar(Ui.fila(t, tx(R.string.restringido),
                tx(R.string.restringido_d)), ir(ficha));
        } else {
            Ui.interruptor(Ui.fila(t, tx(R.string.activadas), null), "activo", true, tx(R.string.activadas));
        }
        t = Ui.tarjeta(pag);
        Ui.interruptor(Ui.fila(t, tx(R.string.ocultar_colores), tx(R.string.ocultar_colores_d)), "invisible", false, tx(R.string.ocultar_colores));
        Ui.interruptor(Ui.fila(t, tx(R.string.ocultar_escribir), tx(R.string.ocultar_escribir_d)), "teclado", true, tx(R.string.ocultar_escribir));
        Ui.interruptor(Ui.fila(t, tx(R.string.animacion), tx(R.string.animacion_d)), "animacion", true, tx(R.string.animacion));
        Ui.alTocar(Ui.fila(t, tx(R.string.donde), tx(R.string.donde_d)), new View.OnClickListener() {
            public void onClick(View v) {
                if (PestanasService.actual != null) PestanasService.actual.ubicar();
                else Toast.makeText(MainActivity.this, tx(R.string.primero_activa), Toast.LENGTH_SHORT).show();
            }
        });
        Ui.alTocar(Ui.fila(t, tx(R.string.a_mover), tx(R.string.mover_d)), new View.OnClickListener() {
            public void onClick(View v) {
                if (PestanasService.actual != null) PestanasService.actual.mover(true);
                else Toast.makeText(MainActivity.this, tx(R.string.primero_activa), Toast.LENGTH_SHORT).show();
            }
        });
        for (int par = 0; par < 3; par++) {
            t = Ui.tarjeta(pag);
            for (int k = 0; k < 2; k++) {
                final int i = par * 2 + k;
                LinearLayout f = Ui.fila(t, Config.titulo(this, i), Config.resumen(this, i));
                View punto = new View(this);
                punto.setBackground(Ui.fondo(this, Config.color(this, i), 12));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 24), Ui.dp(this, 24));
                lp.leftMargin = Ui.dp(this, 10);
                f.addView(punto, lp);
                Ui.interruptor(f, i + "_on", true, Config.titulo(this, i) + " " + (par + 1));
                Ui.alTocar(f, ir(new Intent(this, ControladorActivity.class).putExtra("i", i)));
            }
        }
        t = Ui.tarjeta(pag);
        Ui.alTocar(Ui.fila(t, tx(R.string.apps_iniciador), cuantas("lanzador")),
            ir(new Intent(this, AppsActivity.class).putExtra("clave", "lanzador")));
        int propias = Config.apps(this, "apps_propias").size();
        Ui.alTocar(Ui.fila(t, tx(R.string.por_app), propias == 0 ? tx(R.string.por_app_d) : propias == 1 ? tx(R.string.una_app) : tx(R.string.n_apps, propias)),
            ir(new Intent(this, PorAppActivity.class)));
        Ui.alTocar(Ui.fila(t, tx(R.string.excepciones), cuantas("excepciones")),
            ir(new Intent(this, AppsActivity.class).putExtra("clave", "excepciones")));
        String idioma = T.idioma(this);
        int elegido = java.util.Arrays.asList(T.IDIOMAS).indexOf(idioma);
        Ui.alTocar(Ui.fila(t, "Idioma / Language", elegido == 0 ? tx(R.string.automatico) : T.NOMBRES[elegido]), new View.OnClickListener() {
            public void onClick(View v) { elegirIdioma(); }
        });
        Ui.interruptor(Ui.fila(t, tx(R.string.vibrar), null), "vibrar", true, tx(R.string.vibrar));
        Ui.interruptor(Ui.fila(t, tx(R.string.mostrar_nombre), null), "pista", true, tx(R.string.mostrar_nombre));
        Ui.interruptor(Ui.fila(t, tx(R.string.horizontal), null), "horizontal", false, tx(R.string.horizontal));
        Ui.deslizador(t, tx(R.string.recorrido), "largo", 70, 220, Config.p(this).getInt("largo", 130), " dp");
        Ui.deslizador(t, tx(R.string.vel_raton), "raton_vel", 10, 45, Config.p(this).getInt("raton_vel", 22), "");

        t = Ui.tarjeta(pag);
        Ui.alTocar(Ui.fila(t, tx(R.string.copia), tx(R.string.copia_d)), new View.OnClickListener() {
            public void onClick(View v) { pedir(Intent.ACTION_CREATE_DOCUMENT, 1); }
        });
        Ui.alTocar(Ui.fila(t, tx(R.string.restaurar_t), tx(R.string.restaurar_d)), new View.OnClickListener() {
            public void onClick(View v) { pedir(Intent.ACTION_OPEN_DOCUMENT, 2); }
        });

        t = Ui.tarjeta(pag);
        Ui.fila(t, tx(R.string.redmi), tx(R.string.redmi_d));
        Ui.alTocar(Ui.fila(t, tx(R.string.permisos),
            tx(R.string.permisos_d)), ir(ficha));
        Ui.alTocar(Ui.fila(t, tx(R.string.permiso_brillo), tx(R.string.permiso_brillo_d)),
            ir(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + getPackageName()))));
    }
    private void elegirIdioma() {
        String[] op = T.NOMBRES.clone();
        op[0] = tx(R.string.automatico);
        new AlertDialog.Builder(this).setTitle("Idioma / Language").setSingleChoiceItems(op,
            java.util.Arrays.asList(T.IDIOMAS).indexOf(T.idioma(this)), new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int k) {
                    d.dismiss();
                    Config.p(MainActivity.this).edit().putString("idioma", T.IDIOMAS[k]).apply();
                    pintar();
                }
            }).setNegativeButton(tx(R.string.cancelar), null).show();
    }
    private void pedir(String accion, int codigo) {
        Intent i = new Intent(accion).addCategory(Intent.CATEGORY_OPENABLE);
        if (codigo == 1) i.setType("application/json").putExtra(Intent.EXTRA_TITLE, "edgeflick-ajustes.json");
        else i.setType("*/*"); // al enviarlo por mensajería puede cambiar de tipo
        try { startActivityForResult(i, codigo); }
        catch (ActivityNotFoundException e) { aviso(tx(R.string.sin_archivos)); }
    }
    private void aviso(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    @Override protected void onActivityResult(int codigo, int r, Intent d) {
        if (r != RESULT_OK || d == null || d.getData() == null) return;
        final Uri u = d.getData();
        if (codigo == 1) {
            try (OutputStream o = getContentResolver().openOutputStream(u, "wt")) {
                if (o == null) throw new IOException();
                o.write(Copia.crear(this).getBytes("UTF-8"));
                aviso(tx(R.string.copia_ok));
            } catch (IOException | org.json.JSONException | SecurityException e) { aviso(tx(R.string.copia_mal)); }
            return;
        }
        new AlertDialog.Builder(this).setTitle(tx(R.string.restaurar_q))
            .setMessage(tx(R.string.restaurar_m))
            .setNegativeButton(tx(R.string.cancelar), null).setPositiveButton(tx(R.string.restaurar), new DialogInterface.OnClickListener() {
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
            aviso(tx(R.string.restaurado));
            pintar();
        } catch (IOException | org.json.JSONException | SecurityException e) { aviso(tx(R.string.no_copia)); }
    }
    private String cuantas(String clave) {
        int n = Config.apps(this, clave).size();
        return n == 0 ? tx(R.string.ninguna_elegida) : n == 1 ? tx(R.string.una_app) : tx(R.string.n_apps, n);
    }
}
