package app.pestanas;

import android.service.quicksettings.*;

/** Botón de la barra de ajustes rápidos: oculta o muestra los colores. */
public class ColoresTile extends TileService {
    private String tx(int id, Object... datos) { return T.s(this, id, datos); }
    @Override public void onStartListening() { pintar(); }
    @Override public void onClick() { Config.alternarColores(this); pintar(); }
    private void pintar() {
        Tile t = getQsTile();
        if (t == null) return;
        t.setLabel(tx(R.string.ocultar_colores));
        t.setState(Config.invisible(this) ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        t.updateTile();
    }
}
