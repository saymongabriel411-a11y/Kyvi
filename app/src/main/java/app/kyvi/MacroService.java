package app.kyvi;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.SharedPreferences;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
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

    private static final int[] COLORS = {0xFF4C8DFF, 0xFFEC4899, 0xFF3FCF8E, 0xFFFF9F43, 0xFFA66BFF};
    private final List<Target> targets = new ArrayList<>();
    private WindowManager windows;
    private SharedPreferences prefs;
    private GridLayout menu;
    private TextView fab;
    private Target selected;
    private boolean playing;
    private float alpha;
    private int color;

    @Override
    protected void onServiceConnected() {
        windows = (WindowManager) getSystemService(WINDOW_SERVICE);
        prefs = getSharedPreferences("kyvi", MODE_PRIVATE);
        alpha = prefs.getFloat("alpha", 0.9f);
        color = prefs.getInt("color", 0);

        menu = new GridLayout(this);
        menu.setColumnCount(3);
        add("+ Botão", v -> addTarget(0, 700, 400));
        add("Apagar", v -> remove());
        add("Jogar", v -> play());
        add("Cor", v -> {
            color = (color + 1) % COLORS.length;
            prefs.edit().putInt("color", color).apply();
            paint();
        });
        add("Transparência", v -> {
            alpha = alpha <= 0.35f ? 0.9f : alpha - 0.2f;
            prefs.edit().putFloat("alpha", alpha).apply();
            paint();
        });
        add("Fechar", v -> close());
        add("⏮", v -> media(KeyEvent.KEYCODE_MEDIA_PREVIOUS));
        add("⏯ Música", v -> media(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));
        add("⏭", v -> media(KeyEvent.KEYCODE_MEDIA_NEXT));
        menu.setVisibility(View.GONE);
        windows.addView(menu, params(170, 40));

        fab = label("K");
        WindowManager.LayoutParams p = params(30, 40);
        drag(fab, p, null, () -> {
            if (menu.getVisibility() == View.VISIBLE) close();
            else open();
        });
        windows.addView(fab, p);

        for (String item : prefs.getString("profile", "").split(";")) {
            String[] s = item.split(",");
            if (s.length == 3) addTarget(Integer.parseInt(s[0]), Integer.parseInt(s[1]), Integer.parseInt(s[2]));
        }
        deselect();
        for (Target t : targets) t.view.setVisibility(View.GONE);
        paint();
    }

    private void drag(View view, WindowManager.LayoutParams p, Runnable press, Runnable click) {
        float[] s = new float[5];
        view.setOnTouchListener((v, e) -> {
            float dx = e.getRawX() - s[0], dy = e.getRawY() - s[1];
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                s[0] = e.getRawX();
                s[1] = e.getRawY();
                s[2] = p.x;
                s[3] = p.y;
                s[4] = 0;
                if (press != null) press.run();
            } else if (e.getAction() == MotionEvent.ACTION_MOVE && Math.hypot(dx, dy) > 15) {
                s[4] = 1;
                p.x = (int) (s[2] + dx);
                p.y = (int) (s[3] + dy);
                windows.updateViewLayout(view, p);
            } else if (e.getAction() == MotionEvent.ACTION_UP && s[4] == 0 && click != null) {
                click.run();
            }
            return true;
        });
    }

    private void open() {
        playing = false;
        menu.setVisibility(View.VISIBLE);
        for (Target t : targets) t.view.setVisibility(View.VISIBLE);
        paint();
    }

    private void close() {
        deselect();
        save();
        menu.setVisibility(View.GONE);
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
        fab.setAlpha(0.3f);
    }

    private void paint() {
        for (int i = 0; i < menu.getChildCount(); i++) style(menu.getChildAt(i), 20);
        for (Target t : targets) style(t.view, 70);
        style(fab, 70);
    }

    private void style(View view, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(0xEE171B22);
        d.setCornerRadius(radius);
        d.setStroke(4, COLORS[color]);
        view.setBackground(d);
        view.setAlpha(alpha);
    }

    private void media(int key) {
        AudioManager audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
    }

    private void addTarget(int key, int x, int y) {
        Target t = new Target();
        t.key = key;
        t.view = label(name(key));
        t.p = params(x, y);
        drag(t.view, t.p, () -> select(t), null);
        windows.addView(t.view, t.p);
        targets.add(t);
        style(t.view, 70);
        select(t);
    }

    private void deselect() {
        if (selected != null) selected.view.setText(name(selected.key));
        selected = null;
    }

    private void select(Target t) {
        deselect();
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
        save();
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
                deselect();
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
        button.setOnClickListener(click);
        menu.addView(button);
    }

    private TextView label(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(0xFFFFFFFF);
        view.setTextSize(14);
        view.setGravity(Gravity.CENTER);
        view.setMinWidth(130);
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
        if (fab != null) {
            save();
            for (Target t : targets) windows.removeView(t.view);
            windows.removeView(menu);
            windows.removeView(fab);
        }
        super.onDestroy();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {}

    @Override
    public void onInterrupt() {}
}
