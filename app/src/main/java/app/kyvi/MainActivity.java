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
import android.widget.Button;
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
        root.setBackgroundColor(0xFF0F0A24);
        root.setPadding(32, 24, 32, 24);
        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        Button menu = new Button(this);
        menu.setText("☰ Menu");
        menu.setOnClickListener(this::openMenu);
        root.addView(menu, -2, -2);
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (showingGames) games(); else home();
    }

    private void openMenu(View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        for (String item : new String[]{"Início", "Jogos", "Adicionar jogo", "Cores"}) menu.getMenu().add(item);
        menu.setOnMenuItemClickListener(item -> {
            String title = item.getTitle().toString();
            if (title.equals("Início")) home();
            else if (title.equals("Jogos")) games();
            else if (title.equals("Adicionar jogo")) addGame();
            else colors();
            return true;
        });
        menu.show();
    }

    private void text(String value, int size) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(0xFFFFFFFF);
        view.setPadding(0, 12, 0, 12);
        content.addView(view);
    }

    private void button(String value, Runnable action) {
        Button view = new Button(this);
        view.setText(value);
        view.setTextColor(0xFFFFFFFF);
        view.setBackgroundColor(prefs.getInt("cor", COLORS[0]));
        view.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, 8, 0, 8);
        content.addView(view, p);
    }

    private void home() {
        showingGames = false;
        content.removeAllViews();
        text("Kyvi 0.2", 28);
        boolean on = MacroService.instance != null;
        text(on ? "Serviço: ativado" : "Serviço: desativado", 16);
        if (!on) button("Ativar acessibilidade", () -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        boolean keyboard = false;
        boolean mouse = false;
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice d = InputDevice.getDevice(id);
            if (d == null || d.isVirtual()) continue;
            if (d.getKeyboardType() == InputDevice.KEYBOARD_TYPE_ALPHABETIC) keyboard = true;
            if ((d.getSources() & InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE) mouse = true;
        }
        text("Teclado: " + (keyboard ? "conectado" : "não encontrado"), 16);
        text("Mouse: " + (mouse ? "conectado" : "não encontrado"), 16);
        button("Atualizar", this::home);
        button("Meus jogos", this::games);
    }

    private Set<String> saved() {
        return new LinkedHashSet<>(prefs.getStringSet("jogos", new LinkedHashSet<>()));
    }

    private void games() {
        showingGames = true;
        content.removeAllViews();
        text("Jogos", 24);
        for (String pkg : saved()) {
            Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
            if (launch == null) continue;
            String name;
            try {
                name = getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg, 0)).toString();
            } catch (Exception e) {
                name = pkg;
            }
            button("Entrar para jogar: " + name, () -> play(pkg, launch));
            button("Remover " + name, () -> {
                Set<String> set = saved();
                set.remove(pkg);
                prefs.edit().putStringSet("jogos", set).apply();
                games();
            });
        }
        button("Adicionar jogo", this::addGame);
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
                    if (showingGames) games(); else home();
                }).show();
    }
}
