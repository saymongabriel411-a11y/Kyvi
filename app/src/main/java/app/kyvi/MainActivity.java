package app.kyvi;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.InputDevice;
import android.view.View;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private LinearLayout content;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("kyvi", MODE_PRIVATE);
        LinearLayout root = new LinearLayout(this);
        root.setBackgroundColor(0xFF0E1116);

        LinearLayout side = new LinearLayout(this);
        side.setOrientation(LinearLayout.VERTICAL);
        side.setBackgroundColor(0xFF171B22);
        add(side, "Jogos", v -> games());
        add(side, "Adicionar jogos", v -> choose());
        add(side, "Dispositivos", v -> devices());
        add(side, "Ativação", v -> activation());
        ScrollView menu = new ScrollView(this);
        menu.addView(side);
        root.addView(menu, new LinearLayout.LayoutParams(0, -1, 1));

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(40, 30, 40, 30);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(0, -1, 3));
        setContentView(root);
        games();
    }

    private void add(LinearLayout parent, String text, View.OnClickListener click) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setOnClickListener(click);
        parent.addView(button, -1, -2);
    }

    private void title(String text, int size) {
        content.removeAllViews();
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(0xFFFFFFFF);
        view.setTextSize(size);
        content.addView(view);
    }

    private String label(String pkg) {
        try {
            return getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg, 0)).toString();
        } catch (Exception e) {
            return pkg;
        }
    }

    private void games() {
        Set<String> saved = prefs.getStringSet("games", new HashSet<>());
        title(saved.isEmpty() ? "Nenhum jogo adicionado" : "Toque para entrar e jogar", 22);
        for (String pkg : saved) {
            add(content, label(pkg), v -> {
                Intent intent = getPackageManager().getLaunchIntentForPackage(pkg);
                if (intent != null) startActivity(intent);
            });
        }
        add(content, "+ Adicionar jogo", v -> choose());
    }

    private void choose() {
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = getPackageManager().queryIntentActivities(main, 0);
        apps.sort(new ResolveInfo.DisplayNameComparator(getPackageManager()));
        CharSequence[] names = new CharSequence[apps.size()];
        for (int i = 0; i < names.length; i++) names[i] = apps.get(i).loadLabel(getPackageManager());
        new AlertDialog.Builder(this).setTitle("Escolha o jogo").setItems(names, (dialog, i) -> {
            Set<String> saved = new HashSet<>(prefs.getStringSet("games", new HashSet<>()));
            saved.add(apps.get(i).activityInfo.packageName);
            prefs.edit().putStringSet("games", saved).apply();
            games();
        }).show();
    }

    private void devices() {
        StringBuilder text = new StringBuilder("Dispositivos conectados\n");
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice d = InputDevice.getDevice(id);
            if (d != null && !d.isVirtual() && (d.getSources() & (InputDevice.SOURCE_MOUSE | InputDevice.SOURCE_GAMEPAD)) != 0
                    || d != null && !d.isVirtual() && d.getKeyboardType() == InputDevice.KEYBOARD_TYPE_ALPHABETIC) {
                text.append("\n• ").append(d.getName());
            }
        }
        title(text.toString(), 20);
        add(content, "Atualizar", v -> devices());
    }

    private void activation() {
        title("Para o botão K aparecer, ligue a acessibilidade do Kyvi.\n\nSe o Android disser que a configuração é restrita: abra os dados do app, toque nos três pontos, permita as configurações restritas e tente de novo.\n\nO Kyvi recebe as teclas do teclado para acionar os botões.", 17);
        add(content, "Ligar acessibilidade", v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        add(content, "Abrir dados do app", v -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + getPackageName()))));
    }
}
