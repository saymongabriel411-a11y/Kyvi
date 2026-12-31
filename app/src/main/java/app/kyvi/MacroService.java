package app.kyvi;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.SharedPreferences;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.Build;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import app.kyvi.core.Control;
import app.kyvi.core.Profile;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MacroService extends AccessibilityService {
    static MacroService instance;
    private static final int SIZE = 110;
    private static final int JOY = -1;
    private static final int RADIUS = 160;
    private static final int STEP = 30;

    private static class Point {
        TextView view;
        WindowManager.LayoutParams params;
        int key;
        GestureDescription.StrokeDescription stroke;
        float lastX, lastY;
    }

    private final List<Point> points = new ArrayList<>();
    private final Set<Integer> held = new HashSet<>();
    private final Set<Integer> pressed = new HashSet<>();
    private final ArrayDeque<String> undo = new ArrayDeque<>();
    private final ArrayDeque<String> redo = new ArrayDeque<>();
    private WindowManager windows;
    private SharedPreferences prefs;
    private LinearLayout panel, tools, row;
    private TextView mode;
    private Point selected;
    private String game;
    private boolean playing, busy;
    private int size = SIZE;

    @Override
    protected void onServiceConnected() {
        windows = (WindowManager) getSystemService(WINDOW_SERVICE);
        prefs = getSharedPreferences("kyvi", MODE_PRIVATE);
        instance = this;
    }

    private int color() {
        return prefs.getInt("cor", 0xFF6D28D9);
    }

    void open(String pkg) {
        close();
        game = pkg;
        size = prefs.getInt("size_" + game, SIZE);
        undo.clear();
        redo.clear();
        panel = new LinearLayout(this);
        panel.setGravity(Gravity.CENTER_VERTICAL);
        tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.VERTICAL);
        tools.setPadding(8, 8, 8, 8);
        tools.setBackground(Ui.round(0xEE0F0A24, 40));
        WindowManager.LayoutParams p = params(20, 20);
        TextView handle = label("K");
        handle.setTextSize(20);
        handle.setBackground(circle(color(), SIZE));
        touch(handle, panel, p, () -> tools.setVisibility(tools.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));
        panel.addView(handle, SIZE, SIZE);
        panel.addView(tools);
        newRow();
        tool("+ Tecla", () -> create(0));
        tool("+ Analógico", () -> {
            for (Point point : points) if (point.key == JOY) return;
            create(JOY);
        });
        mode = tool("▶ Jogar", this::toggle);
        mode.setBackground(Ui.round(color(), 32));
        tool("⏮", () -> media(KeyEvent.KEYCODE_MEDIA_PREVIOUS));
        tool("⏯", () -> media(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));
        tool("⏭", () -> media(KeyEvent.KEYCODE_MEDIA_NEXT));
        tool("✕", this::close);
        newRow();
        tool("Duplicar", this::duplicate);
        tool("Apagar", this::removeSelected);
        tool("Desfazer", () -> history(undo, redo));
        tool("Refazer", () -> history(redo, undo));
        tool("Tamanho", this::resize);
        tool("Opacidade", this::opacity);
        windows.addView(panel, p);
        load();
    }

    private void load() {
        for (Control c : Profile.INSTANCE.decode(prefs.getString("pts_" + game, ""))) {
            add(c.getX(), c.getY(), c.getKey());
        }
    }

    private void reload() {
        release();
        selected = null;
        for (Point point : points) windows.removeView(point.view);
        points.clear();
        load();
    }

    private void history(ArrayDeque<String> from, ArrayDeque<String> to) {
        if (playing || from.isEmpty()) {
            toast(playing ? "Volte para a edição" : "Nada para mudar");
            return;
        }
        to.push(prefs.getString("pts_" + game, ""));
        prefs.edit().putString("pts_" + game, from.pop()).apply();
        reload();
    }

    private void resize() {
        if (playing) return;
        int next = size == 90 ? 110 : size == 110 ? 150 : 90;
        int shift = (size - next) / 2;
        for (Point point : points) {
            point.params.x += shift;
            point.params.y += shift;
        }
        size = next;
        prefs.edit().putInt("size_" + game, size)
                .putString("pts_" + game, Profile.INSTANCE.encode(controls())).apply();
        undo.clear();
        redo.clear();
        reload();
    }

    private void create(int key) {
        if (playing) toggle();
        add(300, 300, key);
        save();
    }

    private void duplicate() {
        if (playing || selected == null || selected.key == JOY) {
            toast("Toque em uma tecla na tela para duplicar");
            return;
        }
        add(selected.params.x + size, selected.params.y, 0);
        save();
    }

    private void opacity() {
        float now = prefs.getFloat("alpha", 1f);
        float next = now > 0.8f ? 0.65f : now > 0.5f ? 0.35f : 1f;
        prefs.edit().putFloat("alpha", next).apply();
        for (Point point : points) point.view.setAlpha(next);
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    private void newRow() {
        row = new LinearLayout(this);
        row.setPadding(0, 4, 0, 4);
        tools.addView(row);
    }

    private TextView tool(String text, Runnable action) {
        TextView button = label(text);
        button.setBackground(Ui.round(Ui.CARD, 32));
        button.setPadding(20, 0, 20, 0);
        button.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, 90);
        p.setMargins(4, 0, 4, 0);
        row.addView(button, p);
        return button;
    }

    private TextView label(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(0xFFFFFFFF);
        view.setTextSize(12);
        view.setGravity(Gravity.CENTER);
        view.setMaxLines(1);
        view.setMinWidth(90);
        return view;
    }

    private GradientDrawable circle(int fill, int diameter) {
        GradientDrawable d = Ui.round(fill, diameter / 2f);
        d.setStroke(4, 0xFFFFFFFF);
        return d;
    }

    private WindowManager.LayoutParams params(int x, int y) {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(-2, -2,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        if (Build.VERSION.SDK_INT >= 28) {
            p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
        p.gravity = Gravity.TOP | Gravity.LEFT;
        p.x = x;
        p.y = y;
        return p;
    }

    private void touch(View handle, View window, WindowManager.LayoutParams p, Runnable click) {
        float[] start = new float[4];
        boolean[] moved = new boolean[1];
        handle.setOnTouchListener((v, e) -> {
            float dx = e.getRawX() - start[0];
            float dy = e.getRawY() - start[1];
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                start[0] = e.getRawX();
                start[1] = e.getRawY();
                start[2] = p.x;
                start[3] = p.y;
                moved[0] = false;
            } else if (e.getAction() == MotionEvent.ACTION_MOVE) {
                if (Math.abs(dx) > 15 || Math.abs(dy) > 15) moved[0] = true;
                if (moved[0]) {
                    p.x = (int) (start[2] + dx);
                    p.y = (int) (start[3] + dy);
                    windows.updateViewLayout(window, p);
                }
            } else if (e.getAction() == MotionEvent.ACTION_UP) {
                if (!moved[0]) click.run();
                else if (window != panel) save();
            }
            return true;
        });
    }

    private void add(int x, int y, int key) {
        Point point = new Point();
        point.key = key;
        point.view = label(name(key));
        point.view.setWidth(size);
        point.view.setHeight(size);
        point.view.setBackground(circle(color() & 0xAAFFFFFF, size));
        point.view.setAlpha(prefs.getFloat("alpha", 1f));
        point.params = params(x, y);
        touch(point.view, point.view, point.params, () -> {
            if (selected != null) selected.view.setText(name(selected.key));
            selected = point;
            point.view.setText(point.key == JOY ? "WASD *" : "Tecla?");
        });
        windows.addView(point.view, point.params);
        points.add(point);
    }

    private String name(int key) {
        if (key == JOY) return "WASD";
        return key == 0 ? "?" : KeyEvent.keyCodeToString(key).replace("KEYCODE_", "");
    }

    private void toggle() {
        playing = !playing;
        if (selected != null) selected.view.setText(name(selected.key));
        selected = null;
        release();
        mode.setText(playing ? "✎ Editar" : "▶ Jogar");
        for (Point point : points) point.view.setVisibility(playing ? View.GONE : View.VISIBLE);
        if (playing) tools.setVisibility(View.GONE);
    }

    private void removeSelected() {
        if (selected == null) return;
        windows.removeView(selected.view);
        points.remove(selected);
        selected = null;
        save();
    }

    private List<Control> controls() {
        List<Control> list = new ArrayList<>();
        for (Point point : points) list.add(new Control(point.params.x, point.params.y, point.key));
        return list;
    }

    private void save() {
        if (game == null) return;
        String now = Profile.INSTANCE.encode(controls());
        String old = prefs.getString("pts_" + game, "");
        if (now.equals(old)) return;
        undo.push(old);
        redo.clear();
        prefs.edit().putString("pts_" + game, now).apply();
    }

    private void media(int key) {
        AudioManager audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
    }

    private static boolean isMove(int key) {
        return key == KeyEvent.KEYCODE_W || key == KeyEvent.KEYCODE_A
                || key == KeyEvent.KEYCODE_S || key == KeyEvent.KEYCODE_D;
    }

    private int down(int key) {
        return held.contains(key) || pressed.contains(key) ? 1 : 0;
    }

    @Override
    protected boolean onKeyEvent(KeyEvent e) {
        int key = e.getKeyCode();
        if (panel == null || key == KeyEvent.KEYCODE_BACK || key == KeyEvent.KEYCODE_HOME
                || key == KeyEvent.KEYCODE_POWER || key == KeyEvent.KEYCODE_VOLUME_UP
                || key == KeyEvent.KEYCODE_VOLUME_DOWN) return false;
        if (selected != null && selected.key != JOY) {
            if (e.getAction() == KeyEvent.ACTION_DOWN) {
                for (Point point : points) {
                    if (point.key == key) {
                        point.key = 0;
                        point.view.setText("?");
                    }
                }
                selected.key = key;
                selected.view.setText(name(key));
                selected = null;
                save();
                if (!Profile.INSTANCE.conflicts(controls()).isEmpty()) toast("Essa tecla já é usada pelo analógico WASD");
            }
            return true;
        }
        if (!playing) return false;
        boolean bound = false;
        for (Point point : points) {
            if (point.key == key || (point.key == JOY && isMove(key))) bound = true;
        }
        if (!bound) return false;
        if (e.getAction() == KeyEvent.ACTION_UP) {
            held.remove(key);
        } else if (e.getRepeatCount() == 0) {
            held.add(key);
            pressed.add(key);
        }
        pump();
        return true;
    }

    private void pump() {
        if (busy) return;
        GestureDescription.Builder gesture = new GestureDescription.Builder();
        boolean any = false;
        for (Point point : points) {
            float x = point.params.x + size / 2f;
            float y = point.params.y + size / 2f;
            float tx = x, ty = y;
            boolean want;
            if (point.key == JOY) {
                int dx = down(KeyEvent.KEYCODE_D) - down(KeyEvent.KEYCODE_A);
                int dy = down(KeyEvent.KEYCODE_S) - down(KeyEvent.KEYCODE_W);
                want = dx != 0 || dy != 0;
                tx += dx * RADIUS;
                ty += dy * RADIUS;
            } else {
                want = down(point.key) == 1;
            }
            if (point.stroke == null && !want) continue;
            Path path = new Path();
            if (point.stroke == null) {
                point.lastX = x;
                point.lastY = y;
            }
            path.moveTo(Math.max(point.lastX, 0), Math.max(point.lastY, 0));
            float endX = want ? tx : point.lastX;
            float endY = want ? ty : point.lastY;
            if (endX != point.lastX || endY != point.lastY) path.lineTo(Math.max(endX, 0), Math.max(endY, 0));
            GestureDescription.StrokeDescription next = point.stroke == null
                    ? new GestureDescription.StrokeDescription(path, 0, STEP, true)
                    : point.stroke.continueStroke(path, 0, STEP, want);
            gesture.addStroke(next);
            point.stroke = want ? next : null;
            point.lastX = endX;
            point.lastY = endY;
            any = true;
        }
        pressed.clear();
        if (!any) return;
        busy = true;
        boolean sent = dispatchGesture(gesture.build(), new GestureResultCallback() {
            @Override
            public void onCompleted(GestureDescription description) {
                busy = false;
                pump();
            }

            @Override
            public void onCancelled(GestureDescription description) {
                busy = false;
                release();
            }
        }, null);
        if (!sent) {
            busy = false;
            release();
        }
    }

    private void release() {
        held.clear();
        pressed.clear();
        for (Point point : points) point.stroke = null;
    }

    private void close() {
        if (panel == null) return;
        release();
        for (Point point : points) windows.removeView(point.view);
        points.clear();
        windows.removeView(panel);
        panel = null;
        selected = null;
        playing = false;
    }

    @Override
    public void onDestroy() {
        close();
        instance = null;
        super.onDestroy();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {}

    @Override
    public void onInterrupt() {}
}
