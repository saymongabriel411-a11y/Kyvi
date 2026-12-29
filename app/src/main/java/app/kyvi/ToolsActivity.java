package app.kyvi;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import app.kyvi.core.Profile;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import rikka.shizuku.Shizuku;

public class ToolsActivity extends Activity {
    private final ArrayDeque<String> history = new ArrayDeque<>();
    private SharedPreferences prefs;
    private TextView log, motion;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("kyvi", MODE_PRIVATE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        root.setPadding(48, 32, 48, 32);
        LinearLayout bar = new LinearLayout(this);
        button(bar, "Voltar", this::finish);
        button(bar, "Shizuku", this::shizuku);
        button(bar, "Copiar backup", this::backup);
        button(bar, "Restaurar backup", this::restore);
        root.addView(bar);
        motion = text("Mova o mouse ou o analógico");
        root.addView(motion);
        log = text("Aperte teclas, botões ou clique para testar");
        root.addView(log);
        setContentView(root);
    }

    private void shizuku() {
        try {
            if (!Shizuku.pingBinder()) {
                toast("Shizuku não está rodando. Abra o app Shizuku e inicie");
            } else if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                toast("Shizuku conectado e autorizado");
            } else {
                Shizuku.requestPermission(1);
            }
        } catch (Exception e) {
            toast("Falha no Shizuku: " + e.getMessage());
        }
    }

    private TextView text(String value) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextColor(0xFFFFFFFF);
        view.setTextSize(15);
        view.setPadding(0, 16, 0, 0);
        return view;
    }

    private void button(LinearLayout bar, String value, Runnable action) {
        Button button = new Button(this);
        button.setText(value);
        button.setFocusable(false);
        button.setOnClickListener(v -> action.run());
        bar.addView(button);
    }

    private void add(String line) {
        history.addFirst(line);
        if (history.size() > 8) history.removeLast();
        log.setText(String.join("\n", history));
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(e);
        if (e.getRepeatCount() == 0) {
            add(KeyEvent.keyCodeToString(e.getKeyCode()).replace("KEYCODE_", "")
                    + (e.getAction() == KeyEvent.ACTION_DOWN ? " apertado" : " solto"));
        }
        return true;
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent e) {
        if (e.isFromSource(InputDevice.SOURCE_MOUSE) && e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            add("Clique do mouse, botão " + e.getButtonState());
        }
        return super.dispatchTouchEvent(e);
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent e) {
        if (e.isFromSource(InputDevice.SOURCE_JOYSTICK)) {
            motion.setText(String.format(Locale.US, "Analógico esquerdo %.2f, %.2f   direito %.2f, %.2f",
                    e.getAxisValue(MotionEvent.AXIS_X), e.getAxisValue(MotionEvent.AXIS_Y),
                    e.getAxisValue(MotionEvent.AXIS_Z), e.getAxisValue(MotionEvent.AXIS_RZ)));
        } else if (e.getActionMasked() == MotionEvent.ACTION_SCROLL) {
            add("Rolagem " + e.getAxisValue(MotionEvent.AXIS_VSCROLL));
        } else if (e.getActionMasked() == MotionEvent.ACTION_BUTTON_PRESS) {
            add("Botão do mouse " + e.getActionButton());
        } else {
            motion.setText("Ponteiro em " + (int) e.getX() + ", " + (int) e.getY());
        }
        return true;
    }

    private void toast(String value) {
        Toast.makeText(this, value, Toast.LENGTH_SHORT).show();
    }

    private void backup() {
        StringBuilder out = new StringBuilder("KYVI1\n");
        for (String pkg : prefs.getStringSet("jogos", new HashSet<>())) {
            out.append(pkg).append('|').append(prefs.getString("pts_" + pkg, "")).append('\n');
        }
        ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText("Kyvi", out.toString()));
        toast("Backup copiado. Cole em um lugar seguro");
    }

    private void restore() {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        ClipData clip = clipboard.getPrimaryClip();
        CharSequence raw = clip == null || clip.getItemCount() == 0 ? null : clip.getItemAt(0).getText();
        if (raw == null || !raw.toString().startsWith("KYVI1\n")) {
            toast("Copie primeiro o texto do backup");
            return;
        }
        new AlertDialog.Builder(this).setMessage("Restaurar o backup? Perfis dos mesmos jogos serão substituídos.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Restaurar", (dialog, which) -> {
                    Set<String> games = new HashSet<>(prefs.getStringSet("jogos", new HashSet<>()));
                    SharedPreferences.Editor editor = prefs.edit();
                    for (String line : raw.toString().split("\n")) {
                        int cut = line.indexOf('|');
                        if (cut < 1) continue;
                        String pkg = line.substring(0, cut);
                        games.add(pkg);
                        editor.putString("pts_" + pkg, Profile.INSTANCE.encode(Profile.INSTANCE.decode(line.substring(cut + 1))));
                    }
                    editor.putStringSet("jogos", games).apply();
                    toast("Backup restaurado");
                }).show();
    }
}
