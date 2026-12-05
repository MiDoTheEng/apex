package com.midotheeng.apex;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.hardware.input.InputManager;
import android.os.Build;
import android.os.Bundle;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {
    private WebView web;
    private boolean pageReady = false;
    private InputManager inputs;
    // last axis values sent, so we only talk to JS when the stick actually moves (battery)
    private final float[] sent = new float[]{9, 9, 9, 9, 9, 9};
    private final InputManager.InputDeviceListener padListener = new InputManager.InputDeviceListener() {
        @Override public void onInputDeviceAdded(int id) { announce(InputDevice.getDevice(id)); }
        @Override public void onInputDeviceRemoved(int id) { }
        @Override public void onInputDeviceChanged(int id) { }
    };

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(17, 17, 17));
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(true);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.setVerticalScrollBarEnabled(false);
        web.setHorizontalScrollBarEnabled(false);
        web.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView v, String url) {
                pageReady = true;
                js("window.__nativePad=1");
                for (int id : InputDevice.getDeviceIds()) announce(InputDevice.getDevice(id));
            }
        });
        inputs = (InputManager) getSystemService(Context.INPUT_SERVICE);
        setContentView(web);
        immersive();
        if (saved != null) web.restoreState(saved);
        else web.loadUrl("file:///android_asset/index.html");
    }

    private void immersive() {
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController c = getWindow().getInsetsController();
            if (c != null) {
                c.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
    }

    /* ---------- game controllers (Switch Pro, Xbox, PlayStation...) ---------- */
    private static boolean isPad(InputDevice d) {
        if (d == null || d.isVirtual()) return false;
        int src = d.getSources();
        return (src & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
                || (src & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK;
    }

    private void announce(InputDevice d) {
        if (!pageReady || !isPad(d)) return;
        String name = d.getName() == null ? "" : d.getName().replaceAll("[^A-Za-z0-9 ()+-]", "");
        js("window.__pad&&__pad.connected('" + name + "')");
    }

    private void js(String code) { if (pageReady) web.evaluateJavascript(code, null); }

    private static float axis(MotionEvent e, InputDevice d, int a) {
        InputDevice.MotionRange r = d == null ? null : d.getMotionRange(a, e.getSource());
        if (r == null) return 0;
        float v = e.getAxisValue(a), flat = Math.max(r.getFlat(), 0.08f);
        return Math.abs(v) > flat ? v : 0;
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent e) {
        int src = e.getSource();
        if ((src & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
                && e.getAction() == MotionEvent.ACTION_MOVE) {
            InputDevice d = e.getDevice();
            float[] v = new float[]{
                    axis(e, d, MotionEvent.AXIS_X), axis(e, d, MotionEvent.AXIS_Y),
                    axis(e, d, MotionEvent.AXIS_HAT_X), axis(e, d, MotionEvent.AXIS_HAT_Y),
                    Math.max(axis(e, d, MotionEvent.AXIS_LTRIGGER), axis(e, d, MotionEvent.AXIS_BRAKE)),
                    Math.max(axis(e, d, MotionEvent.AXIS_RTRIGGER), axis(e, d, MotionEvent.AXIS_GAS))};
            boolean changed = false;
            for (int i = 0; i < 6; i++) {
                v[i] = Math.round(v[i] * 50) / 50f;
                if (v[i] != sent[i]) { changed = true; sent[i] = v[i]; }
            }
            if (changed) js("window.__pad&&__pad.axes(" + v[0] + "," + v[1] + "," + v[2] + "," + v[3] + "," + v[4] + "," + v[5] + ")");
            return true;
        }
        return super.dispatchGenericMotionEvent(e);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int src = e.getSource(), code = e.getKeyCode();
        boolean fromPad = (src & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
                || (src & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK;
        boolean padKey = KeyEvent.isGamepadButton(code)
                || (fromPad && (code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN
                || code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT
                || code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_BACK));
        if (padKey && (e.getAction() == KeyEvent.ACTION_DOWN || e.getAction() == KeyEvent.ACTION_UP)) {
            if (e.getRepeatCount() == 0)
                js("window.__pad&&__pad.key(" + code + "," + (e.getAction() == KeyEvent.ACTION_DOWN) + ")");
            return true;
        }
        return super.dispatchKeyEvent(e);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) immersive();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    // Battery: fully stop JS timers, animation and audio when the game is not on screen.
    @Override
    protected void onPause() {
        super.onPause();
        web.onPause();
        web.pauseTimers();
        if (inputs != null) inputs.unregisterInputDeviceListener(padListener);
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.resumeTimers();
        web.onResume();
        if (inputs != null) inputs.registerInputDeviceListener(padListener, null);
    }

    @Override
    protected void onDestroy() {
        web.destroy();
        super.onDestroy();
    }
}
