package fr.stopscroll;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

public class MainActivity extends Activity {

    private TextView status;
    private TextView counter;
    private Button openSettings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SharedPreferences prefs = Prefs.get(this);
        int pad = dp(24);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(pad, dp(48), pad, pad);
        col.setBackgroundColor(Color.parseColor("#101114"));

        TextView title = text("StopScroll", 30, Color.WHITE);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        col.addView(title);
        col.addView(space(4));
        col.addView(text("Bloque les Reels Instagram et les Shorts YouTube.", 15, Color.parseColor("#A0A3AB")));
        col.addView(space(28));

        status = text("", 16, Color.WHITE);
        status.setPadding(dp(16), dp(14), dp(16), dp(14));
        col.addView(status);
        col.addView(space(12));

        openSettings = new Button(this);
        openSettings.setText("Activer dans les réglages d'accessibilité");
        openSettings.setAllCaps(false);
        openSettings.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        col.addView(openSettings);
        col.addView(space(24));

        col.addView(toggle("Bloquer les Reels (Instagram)", Prefs.BLOCK_REELS, prefs));
        col.addView(toggle("   ↳ Autoriser les Reels envoyés en message", Prefs.ALLOW_DM_REELS, prefs));
        col.addView(space(8));
        col.addView(toggle("Bloquer les Shorts (YouTube)", Prefs.BLOCK_SHORTS, prefs));
        col.addView(space(28));

        counter = text("", 15, Color.parseColor("#A0A3AB"));
        col.addView(counter);
        col.addView(space(28));

        col.addView(text(
                "Comment ça marche : dès qu'un lecteur de Reels ou de Shorts s'ouvre, "
                + "l'appli appuie sur « Retour » à ta place. Un Reel ouvert depuis une "
                + "conversation reste visible, mais si tu fais défiler vers le suivant, "
                + "tu reviens à la conversation. Elle ne lit que les écrans "
                + "d'Instagram et de YouTube, et rien n'est envoyé nulle part.\n\n"
                + "Si l'interrupteur est grisé dans les réglages : Paramètres › Applications › "
                + "StopScroll › ⋮ (en haut à droite) › « Autoriser les paramètres restreints », "
                + "puis réessaie.",
                13, Color.parseColor("#7C808A")));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.parseColor("#101114"));
        scroll.addView(col);
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean on = isServiceEnabled();
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(12));
        bg.setColor(Color.parseColor(on ? "#1E3A2A" : "#3A1E22"));
        status.setBackground(bg);
        status.setText(on ? "✅  Blocage actif" : "⛔  Blocage inactif — active le service ci-dessous");
        openSettings.setText(on ? "Réglages d'accessibilité" : "Activer dans les réglages d'accessibilité");

        SharedPreferences p = Prefs.get(this);
        counter.setText("Bloqués jusqu'ici : " + p.getInt(Prefs.COUNT_REELS, 0) + " Reels · "
                + p.getInt(Prefs.COUNT_SHORTS, 0) + " Shorts");
    }

    private boolean isServiceEnabled() {
        String enabled = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (TextUtils.isEmpty(enabled)) return false;
        ComponentName me = new ComponentName(this, BlockerService.class);
        TextUtils.SimpleStringSplitter split = new TextUtils.SimpleStringSplitter(':');
        split.setString(enabled);
        for (String s : split) {
            ComponentName c = ComponentName.unflattenFromString(s);
            if (me.equals(c)) return true;
        }
        return false;
    }

    private Switch toggle(String label, String key, SharedPreferences prefs) {
        Switch s = new Switch(this);
        s.setText(label);
        s.setTextColor(Color.WHITE);
        s.setTextSize(16);
        s.setPadding(0, dp(8), 0, dp(8));
        s.setChecked(prefs.getBoolean(key, true));
        s.setOnCheckedChangeListener((b, checked) -> prefs.edit().putBoolean(key, checked).apply());
        return s;
    }

    private TextView text(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setGravity(Gravity.START);
        return t;
    }

    private TextView space(int h) {
        TextView t = new TextView(this);
        t.setHeight(dp(h));
        return t;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
