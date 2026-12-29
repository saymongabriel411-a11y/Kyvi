package app.kyvi;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.SharedPreferences;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.widget.*;
import java.util.*;

public class MacroService extends AccessibilityService {
    private static class Target {
        TextView view;
        WindowManager.LayoutParams p;
        int key, x, y;
    }

    private final List<Target> targets = new ArrayList<>();
    private WindowManager windows;
    private SharedPreferences prefs;
    private LinearLayout panel;
    private View handle;
    private Target selected;
    private boolean playing;
    private float alpha;

    @Override
    protected void onServiceConnected() {
        windows = (WindowManager) getSystemService(WINDOW_SERVICE);
        prefs = getSharedPreferences("kyvi", MODE_PRIVATE);
        alpha = prefs.getFloat("alpha", 0.9f);

        panel = new LinearLayout(this);
        add("+ Botão", v -> addTarget(0, 500, 400));
        add("Jogar", v -> play());
        add("Visual", v -> fade());
        add("Apagar", v -> remove());
        add("Fechar", v -> close());
        panel.setVisibility(View.GONE);
        windows.addView(panel, params(60, 40));

        // Puxador: arraste da borda para dentro para abrir
        handle = new View(this);
        handle.setBackground(shape(0xCCEC4899, 20));
        float[] start = new float[1];
        handle.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) start[0] = e.getRawX();
            if (e.getAction() == MotionEvent.ACTION_UP && e.getRawX() - start[0] > 50) open();
            return true;
        });
        WindowManager.LayoutParams p = params(0, 250);
        p.width = 36;
        p.height = 220;
        windows.addView(handle, p);

        for (String item : prefs.getString("profile", "").split(";")) {
            String[] s = item.split(",");
            if (s.length == 3) addTarget(Integer.parseInt(s[0]), Integer.parseInt(s[1]), Integer.parseInt(s[2]));
        }
        for (Target t : targets) t.view.setVisibility(View.GONE);
        selected = null;
    }

    private void open() {
        playing = false;
        handle.setAlpha(1f);
        panel.setVisibility(View.VISIBLE);
        for (Target t : targets) t.view.setVisibility(View.VISIBLE);
    }

    private void close() {
        save();
        selected = null;
        panel.setVisibility(View.GONE);
        for (Target t : targets) t.view.setVisibility(View.GONE);
    }

    private void play() {
        for (Target t : targets) {
            int[] xy = new int[2];
            t.view.getLocationOnScreen(xy);
            t.x = xy[0] + t.view.getWidth() / 2;
            t.y = xy[1] + t.view.getHeight() / 2;
        }
        close();
        playing = true;
        handle.setAlpha(0.3f);
    }

    private void fade() {
        alpha = alpha <= 0.35f ? 0.9f : alpha - 0.2f;
        for (Target t : targets) t.view.setAlpha(alpha);
        panel.setAlpha(alpha);
        prefs.edit().putFloat("alpha", alpha).apply();
    }

    private void addTarget(int key, int x, int y) {
        Target t = new Target();
        t.key = key;
        t.view = label(name(key));
        t.view.setBackground(shape(0xCC0F0A24, 70));
        t.view.setAlpha(alpha);
        t.p = params(x, y);
        float[] s = new float[4];
        t.view.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                select(t);
                s[0] = e.getRawX();
                s[1] = e.getRawY();
                s[2] = t.p.x;
                s[3] = t.p.y;
            } else if (e.getAction() == MotionEvent.ACTION_MOVE) {
                t.p.x = (int) (s[2] + e.getRawX() - s[0]);
                t.p.y = (int) (s[3] + e.getRawY() - s[1]);
                windows.updateViewLayout(t.view, t.p);
            }
            return true;
        });
        windows.addView(t.view, t.p);
        targets.add(t);
        select(t);
    }

    private void select(Target t) {
        if (selected != null) selected.view.setText(name(selected.key));
        selected = t;
        t.view.setText("Tecla?");
    }

    private String name(int key) {
        return key == 0 ? "?" : KeyEvent.keyCodeToString(key).replace("KEYCODE_", "");
    }

    private void remove() {
        if (selected == null) return;
        windows.removeView(selected.view);
        targets.remove(selected);
        selected = null;
    }

    private void save() {
        StringBuilder b = new StringBuilder();
        for (Target t : targets) b.append(t.key).append(',').append(t.p.x).append(',').append(t.p.y).append(';');
        prefs.edit().putString("profile", b.toString()).apply();
    }

    @Override
    protected boolean onKeyEvent(KeyEvent e) {
        int key = e.getKeyCode();
        if (key == KeyEvent.KEYCODE_BACK || key == KeyEvent.KEYCODE_HOME
                || key == KeyEvent.KEYCODE_VOLUME_UP || key == KeyEvent.KEYCODE_VOLUME_DOWN) return false;
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0;
        if (selected != null) {
            if (down) {
                selected.key = key;
                selected.view.setText(name(key));
                selected = null;
                save();
            }
            return true;
        }
        if (!playing) return false;
        for (Target t : targets) {
            if (t.key == key) {
                if (down) tap(t.x, t.y);
                return true;
            }
        }
        return false;
    }

    private void tap(int x, int y) {
        Path path = new Path();
        path.moveTo(Math.max(x, 0), Math.max(y, 0));
        dispatchGesture(new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path, 0, 50))
                .build(), null, null);
    }

    private void add(String text, View.OnClickListener click) {
        TextView button = label(text);
        button.setBackground(shape(0xEE0F0A24, 30));
        button.setOnClickListener(click);
        panel.addView(button);
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        d.setStroke(3, 0xFFEC4899);
        return d;
    }

    private TextView label(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(0xFFFFFFFF);
        view.setTextSize(15);
        view.setGravity(Gravity.CENTER);
        view.setMinWidth(140);
        view.setMinHeight(130);
        view.setPadding(20, 0, 20, 0);
        return view;
    }

    private WindowManager.LayoutParams params(int x, int y) {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(-2, -2,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.LEFT;
        p.x = x;
        p.y = y;
        return p;
    }

    @Override
    public void onDestroy() {
        if (handle != null) {
            save();
            for (Target t : targets) windows.removeView(t.view);
            windows.removeView(panel);
            windows.removeView(handle);
        }
        super.onDestroy();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {}

    @Override
    public void onInterrupt() {}
}
