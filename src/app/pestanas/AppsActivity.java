package app.pestanas;

import android.app.Activity;
import android.content.*;
import android.content.pm.*;
import android.graphics.Color;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Con "clave" marca varias apps; sin ella devuelve una sola. */
public class AppsActivity extends Activity {
    private String tx(int id, Object... datos) { return T.s(this, id, datos); }
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        final String clave = getIntent().getStringExtra("clave");
        final Set<String> elegidas = clave == null ? new TreeSet<String>() : Config.apps(this, clave);
        final List<ResolveInfo> apps = Config.instaladas(this);
        final PackageManager pm = getPackageManager();

        LinearLayout raiz = Ui.caja(this, true);
        TextView t = Ui.texto(this, clave == null ? tx(R.string.elige_una) : tx(R.string.elige_varias), 26, Color.WHITE);
        t.setPadding(Ui.dp(this, 26), Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 14));
        raiz.addView(t);
        final ListView lista = new ListView(this);
        lista.setDivider(null);
        final BaseAdapter ad = new BaseAdapter() {
            public int getCount() { return apps.size(); }
            public Object getItem(int k) { return apps.get(k); }
            public long getItemId(int k) { return k; }
            public View getView(int k, View v, ViewGroup g) {
                Context c = AppsActivity.this;
                LinearLayout f = (LinearLayout) v;
                if (f == null) {
                    f = Ui.caja(c, false);
                    f.setGravity(Gravity.CENTER_VERTICAL);
                    f.setPadding(Ui.dp(c, 26), Ui.dp(c, 10), Ui.dp(c, 20), Ui.dp(c, 10));
                    f.addView(new ImageView(c), new LinearLayout.LayoutParams(Ui.dp(c, 40), Ui.dp(c, 40)));
                    TextView n = Ui.texto(c, "", 17, Color.WHITE);
                    n.setPadding(Ui.dp(c, 16), 0, Ui.dp(c, 8), 0);
                    f.addView(n, new LinearLayout.LayoutParams(0, -2, 1));
                    CheckBox x = new CheckBox(c);
                    x.setClickable(false); x.setFocusable(false);
                    x.setVisibility(clave == null ? View.GONE : View.VISIBLE);
                    f.addView(x);
                }
                ApplicationInfo ai = apps.get(k).activityInfo.applicationInfo;
                ((ImageView) f.getChildAt(0)).setImageDrawable(ai.loadIcon(pm));
                ((TextView) f.getChildAt(1)).setText(ai.loadLabel(pm));
                ((CheckBox) f.getChildAt(2)).setChecked(elegidas.contains(ai.packageName));
                return f;
            }
        };
        lista.setAdapter(ad);
        lista.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> a, View v, int k, long id) {
                String pk = apps.get(k).activityInfo.packageName;
                if (clave == null) {
                    setResult(RESULT_OK, new Intent().putExtra("paquete", pk));
                    finish();
                    return;
                }
                if (!elegidas.remove(pk)) elegidas.add(pk);
                Config.p(AppsActivity.this).edit().putStringSet(clave, new HashSet<>(elegidas)).apply();
                ad.notifyDataSetChanged();
            }
        });
        raiz.addView(lista, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(raiz);
    }
}
