package app.kyvi;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {
    private static final String[] COLOR_NAMES = {"Roxo", "Rosa", "Azul", "Verde", "Vermelho"};
    private static final int[] COLORS = {0xFF6D28D9, 0xFFDB2777, 0xFF2563EB, 0xFF059669, 0xFFDC2626};
    private SharedPreferences prefs;
    private LinearLayout content;
    private boolean showingGames;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("kyvi", MODE_PRIVATE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        root.setPadding(dp(24), dp(12), dp(24), dp(12));
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        header.addView(logo, dp(40), dp(40));
        TextView title = view("Kyvi", 24);
        title.setPadding(dp(12), 0, 0, 0);
        header.addView(title);
        root.addView(header);
        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        TextView menu = view("☰  Menu", 16);
        menu.setBackground(Ui.round(Ui.CARD, dp(24)));
        menu.setPadding(dp(20), dp(12), dp(20), dp(12));
        menu.setOnClickListener(this::openMenu);
        root.addView(menu, -2, -2);
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        if (showingGames) games(); else home();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private TextView view(String value, int size) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(0xFFFFFFFF);
        return view;
    }

    private void openMenu(View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        for (String item : new String[]{"Início", "Jogos", "Adicionar jogo", "Ferramentas", "Cores"}) menu.getMenu().add(item);
        menu.setOnMenuItemClickListener(item -> {
            String title = item.getTitle().toString();
            if (title.equals("Início")) home();
            else if (title.equals("Jogos")) games();
            else if (title.equals("Adicionar jogo")) addGame();
            else if (title.equals("Ferramentas")) startActivity(new Intent(this, ToolsActivity.class));
            else colors();
            return true;
        });
        menu.show();
    }

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(Ui.round(Ui.CARD, dp(16)));
        card.setPadding(dp(16), dp(12), dp(16), dp(12));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(10);
        content.addView(card, p);
        return card;
    }

    private void row(String label, String action, Runnable run) {
        LinearLayout card = card();
        card.addView(view(label, 16), new LinearLayout.LayoutParams(0, -2, 1));
        if (action != null) pill(card, action, prefs.getInt("cor", COLORS[0]), run);
    }

    private void pill(LinearLayout card, String text, int color, Runnable run) {
        TextView pill = view(text, 14);
        pill.setBackground(Ui.round(color, dp(20)));
        pill.setPadding(dp(18), dp(10), dp(18), dp(10));
        pill.setOnClickListener(v -> run.run());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.leftMargin = dp(8);
        card.addView(pill, p);
    }

    private void home() {
        showingGames = false;
        content.removeAllViews();
        if (MacroService.instance != null) row("●  Serviço ativado", null, null);
        else row("○  Serviço desativado", "Ativar", () -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        boolean keyboard = false;
        boolean mouse = false;
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice d = InputDevice.getDevice(id);
            if (d == null || d.isVirtual()) continue;
            if (d.getKeyboardType() == InputDevice.KEYBOARD_TYPE_ALPHABETIC) keyboard = true;
            if ((d.getSources() & InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE) mouse = true;
        }
        row("Teclado: " + (keyboard ? "conectado" : "não encontrado"), "Atualizar", this::home);
        row("Mouse: " + (mouse ? "conectado (mira ainda não funciona)" : "não encontrado"), null, null);
        row("Seus jogos", "Abrir", this::games);
    }

    private Set<String> saved() {
        return new LinkedHashSet<>(prefs.getStringSet("jogos", new LinkedHashSet<>()));
    }

    private void games() {
        showingGames = true;
        content.removeAllViews();
        for (String pkg : saved()) {
            Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
            if (launch == null) continue;
            LinearLayout card = card();
            String name = pkg;
            try {
                ImageView icon = new ImageView(this);
                icon.setImageDrawable(getPackageManager().getApplicationIcon(pkg));
                card.addView(icon, dp(40), dp(40));
                name = getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg, 0)).toString();
            } catch (Exception ignored) {
            }
            TextView label = view(name, 16);
            label.setPadding(dp(12), 0, 0, 0);
            card.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
            pill(card, "▶  Entrar para jogar", prefs.getInt("cor", COLORS[0]), () -> play(pkg, launch));
            pill(card, "Remover", 0xFF3A3360, () -> {
                Set<String> set = saved();
                set.remove(pkg);
                prefs.edit().putStringSet("jogos", set).apply();
                games();
            });
        }
        if (content.getChildCount() == 0) row("Nenhum jogo ainda. Toque em Menu > Adicionar jogo.", null, null);
    }

    private void play(String pkg, Intent launch) {
        if (MacroService.instance == null) {
            home();
            return;
        }
        MacroService.instance.open(pkg);
        startActivity(launch);
    }

    private void addGame() {
        Intent query = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = getPackageManager().queryIntentActivities(query, 0);
        apps.sort(new ResolveInfo.DisplayNameComparator(getPackageManager()));
        List<String> names = new ArrayList<>();
        for (ResolveInfo app : apps) names.add(app.loadLabel(getPackageManager()).toString());
        new AlertDialog.Builder(this).setTitle("Escolha o jogo")
                .setItems(names.toArray(new String[0]), (dialog, i) -> {
                    Set<String> set = saved();
                    set.add(apps.get(i).activityInfo.packageName);
                    prefs.edit().putStringSet("jogos", set).apply();
                    games();
                }).show();
    }

    private void colors() {
        new AlertDialog.Builder(this).setTitle("Cor do Kyvi")
                .setItems(COLOR_NAMES, (dialog, i) -> {
                    prefs.edit().putInt("cor", COLORS[i]).apply();
                    refresh();
                }).show();
    }
}
