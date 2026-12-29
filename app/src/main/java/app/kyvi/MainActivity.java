package app.kyvi;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.View;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private static final int BG = 0xFF0E1116, CARD = 0xFF171B22, LINE = 0xFF272D37;
    private static final int BLUE = 0xFF4C8DFF, WHITE = 0xFFF2F4F7, GRAY = 0xFF8B93A1;
    private static final String[] PAGES = {"Início", "Jogos", "Adicionar jogos", "Dispositivos", "Ativação"};
    private final TextView[] items = new TextView[PAGES.length];
    private LinearLayout side, content, footer;
    private SharedPreferences prefs;
    private String picked;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("kyvi", MODE_PRIVATE);
        LinearLayout root = new LinearLayout(this);
        root.setBackgroundColor(BG);

        side = column();
        side.setBackgroundColor(CARD);
        side.setPadding(dp(10), dp(12), dp(10), dp(8));
        side.addView(text("Kyvi", 24, WHITE, true));
        LinearLayout list = column();
        for (int i = 0; i < PAGES.length; i++) {
            int page = i;
            items[i] = text(PAGES[i], 15, GRAY, false);
            items[i].setOnClickListener(v -> show(page));
            list.addView(items[i], -1, -2);
        }
        ScrollView menu = new ScrollView(this);
        menu.addView(list);
        side.addView(menu, new LinearLayout.LayoutParams(-1, 0, 1));
        TextView hide = text("☰  Recolher menu", 13, GRAY, false);
        side.addView(hide);
        root.addView(side, dp(190), -1);

        LinearLayout main = column();
        main.setPadding(dp(24), dp(16), dp(24), dp(16));
        TextView reopen = text("☰ Menu", 14, BLUE, true);
        reopen.setVisibility(View.GONE);
        hide.setOnClickListener(v -> {
            side.setVisibility(View.GONE);
            reopen.setVisibility(View.VISIBLE);
        });
        reopen.setOnClickListener(v -> {
            side.setVisibility(View.VISIBLE);
            reopen.setVisibility(View.GONE);
        });
        main.addView(reopen);
        content = column();
        ScrollView scroll = new ScrollView(this);
        scroll.addView(content);
        main.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        footer = column();
        footer.setGravity(Gravity.END);
        main.addView(footer);
        root.addView(main, new LinearLayout.LayoutParams(0, -1, 1));
        setContentView(root);
        show(1);
    }

    private void show(int page) {
        if (page == 2) {
            choose();
            return;
        }
        for (int i = 0; i < items.length; i++) {
            items[i].setTextColor(i == page ? WHITE : GRAY);
            items[i].setBackground(i == page ? shape(0xFF1D2A44, 0xFF1D2A44) : null);
        }
        content.removeAllViews();
        footer.removeAllViews();
        content.addView(text(PAGES[page], 24, WHITE, true));
        if (page == 0) {
            boolean on = String.valueOf(Settings.Secure.getString(getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)).contains(getPackageName());
            row("Acessibilidade", on ? "Ligada: o botão K está disponível." : "Desligada: toque para ativar.", v -> show(4));
        } else if (page == 1) {
            games();
        } else if (page == 3) {
            devices();
        } else {
            row("Depuração sem fio", "Em breve", null);
            row("Shizuku", "Em breve", null);
            row("Acessibilidade  ›", "Necessária para o botão K e o teclado.",
                    v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
            row("Configuração restrita?  ›", "Abra os dados do app, toque nos três pontos e permita.",
                    v -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:" + getPackageName()))));
        }
    }

    private void games() {
        Set<String> saved = prefs.getStringSet("games", new HashSet<>());
        content.addView(text(saved.isEmpty() ? "Nenhum jogo adicionado" : "Sua biblioteca: toque para escolher", 14, GRAY, false));
        for (String pkg : saved) {
            String name = pkg;
            try {
                name = getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg, 0)).toString();
            } catch (Exception ignored) {
            }
            row(name, pkg.equals(picked) ? "● Escolhido" : "Toque para escolher", v -> {
                picked = pkg;
                show(1);
            });
        }
        footer.addView(button("+  Adicionar jogo", v -> choose()), -2, -2);
        footer.addView(button("Entrar para jogar", v -> {
            Intent intent = picked == null ? null : getPackageManager().getLaunchIntentForPackage(picked);
            if (intent != null) startActivity(intent);
            else Toast.makeText(this, "Escolha um jogo primeiro", Toast.LENGTH_SHORT).show();
        }), -2, -2);
    }

    private void choose() {
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = getPackageManager().queryIntentActivities(main, 0);
        apps.sort(new ResolveInfo.DisplayNameComparator(getPackageManager()));
        CharSequence[] names = new CharSequence[apps.size()];
        for (int i = 0; i < names.length; i++) names[i] = apps.get(i).loadLabel(getPackageManager());
        new AlertDialog.Builder(this).setTitle("Escolha o jogo").setItems(names, (dialog, i) -> {
            Set<String> saved = new HashSet<>(prefs.getStringSet("games", new HashSet<>()));
            picked = apps.get(i).activityInfo.packageName;
            saved.add(picked);
            prefs.edit().putStringSet("games", saved).apply();
            show(1);
        }).show();
    }

    private void devices() {
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice d = InputDevice.getDevice(id);
            if (d == null || d.isVirtual()) continue;
            boolean keyboard = d.getKeyboardType() == InputDevice.KEYBOARD_TYPE_ALPHABETIC;
            boolean mouse = (d.getSources() & InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE;
            if (keyboard || mouse) row(d.getName(), "● Conectado", null);
        }
        footer.addView(button("Atualizar", v -> show(3)), -2, -2);
    }

    private void row(String name, String detail, View.OnClickListener click) {
        LinearLayout box = column();
        box.setBackground(shape(CARD, LINE));
        box.addView(text(name, 16, WHITE, true));
        box.addView(text(detail, 13, GRAY, false));
        box.setOnClickListener(click);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(10);
        content.addView(box, p);
    }

    private TextView button(String label, View.OnClickListener click) {
        TextView view = text(label, 15, WHITE, true);
        view.setBackground(shape(BLUE, BLUE));
        view.setOnClickListener(click);
        return view;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(null, bold ? Typeface.BOLD : Typeface.NORMAL);
        view.setPadding(dp(14), dp(7), dp(14), dp(7));
        return view;
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private GradientDrawable shape(int fill, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setStroke(dp(1), stroke);
        d.setCornerRadius(dp(10));
        return d;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
}
