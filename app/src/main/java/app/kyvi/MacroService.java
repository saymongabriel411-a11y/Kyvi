package app.kyvi;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

public class MacroService extends AccessibilityService {
    private final List<View> points = new ArrayList<>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private WindowManager windows;
    private LinearLayout panel;
    private boolean running;

    @Override
    protected void onServiceConnected() {
        windows = (WindowManager) getSystemService(WINDOW_SERVICE);
        panel = new LinearLayout(this);
        WindowManager.LayoutParams params = params(40, 200);
        TextView handle = label("Kyvi");
        drag(handle, panel, params);
        panel.addView(handle);
        add("+", v -> addPoint());
        add("▶", v -> play());
        add("X", v -> clear());
        windows.addView(panel, params);
    }

    private void add(String text, View.OnClickListener click) {
        TextView button = label(text);
        button.setOnClickListener(click);
        panel.addView(button);
    }

    private TextView label(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(Color.WHITE);
        view.setTextSize(18);
        view.setGravity(Gravity.CENTER);
        view.setMinWidth(120);
        view.setMinHeight(120);
        view.setBackgroundColor(0xDD0F0A24);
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

    private void drag(View handle, View window, WindowManager.LayoutParams p) {
        float[] start = new float[4];
        handle.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                start[0] = e.getRawX();
                start[1] = e.getRawY();
                start[2] = p.x;
                start[3] = p.y;
            } else if (e.getAction() == MotionEvent.ACTION_MOVE) {
                p.x = (int) (start[2] + e.getRawX() - start[0]);
                p.y = (int) (start[3] + e.getRawY() - start[1]);
                windows.updateViewLayout(window, p);
            }
            return true;
        });
    }

    private void addPoint() {
        if (running) return;
        TextView point = label(String.valueOf(points.size() + 1));
        point.setBackgroundColor(0xBBEC4899);
        WindowManager.LayoutParams p = params(300, 500);
        drag(point, point, p);
        windows.addView(point, p);
        points.add(point);
    }

    private void play() {
        if (running || points.isEmpty()) return;
        running = true;
        List<int[]> targets = new ArrayList<>();
        for (View point : points) {
            int[] xy = new int[2];
            point.getLocationOnScreen(xy);
            xy[0] += point.getWidth() / 2;
            xy[1] += point.getHeight() / 2;
            targets.add(xy);
            point.setVisibility(View.GONE);
        }
        for (int i = 0; i < targets.size(); i++) {
            int[] t = targets.get(i);
            handler.postDelayed(() -> tap(t[0], t[1]), 200 + i * 250L);
        }
        handler.postDelayed(() -> {
            for (View point : points) point.setVisibility(View.VISIBLE);
            running = false;
        }, 200 + targets.size() * 250L);
    }

    private void tap(int x, int y) {
        Path path = new Path();
        path.moveTo(Math.max(x, 0), Math.max(y, 0));
        dispatchGesture(new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path, 0, 50))
                .build(), null, null);
    }

    private void clear() {
        handler.removeCallbacksAndMessages(null);
        running = false;
        for (View point : points) windows.removeView(point);
        points.clear();
    }

    @Override
    public void onDestroy() {
        if (panel != null) {
            clear();
            windows.removeView(panel);
        }
        super.onDestroy();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {}

    @Override
    public void onInterrupt() {}
}
