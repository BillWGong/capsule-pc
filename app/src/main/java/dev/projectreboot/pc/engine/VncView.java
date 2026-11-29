package dev.projectreboot.pc.engine;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;

/** Renders the VNC framebuffer with letterboxing and implements trackpad/direct input. */
public final class VncView extends View {

    public static final int MODE_TRACKPAD = 0;
    public static final int MODE_DIRECT = 1;

    private Bitmap bitmap;
    private int guestW = 1;
    private int guestH = 1;
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint bg = new Paint();
    private VncClient client;
    private int mode = MODE_TRACKPAD;

    private float pointerX;
    private float pointerY;
    private float lastX;
    private float lastY;
    private boolean moved;
    private long downAt;
    private boolean twoFinger;
    private float twoY;
    private boolean twoTapCandidate;
    private int activePointer = -1;
    private float scrollAcc;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable longPress;

    public VncView(Context c) {
        super(c);
        bg.setColor(Color.BLACK);
        setFocusable(true);
        setClickable(true);
    }

    public void setClient(VncClient c) {
        client = c;
        pointerX = 320;
        pointerY = 240;
    }

    public void setMode(int m) {
        mode = m;
    }

    public int mode() {
        return mode;
    }

    public void setFrame(Bitmap b, int w, int h) {
        boolean first = bitmap == null;
        bitmap = b;
        guestW = Math.max(1, w);
        guestH = Math.max(1, h);
        if (first) {
            pointerX = guestW / 2f;
            pointerY = guestH / 2f;
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.drawRect(0, 0, getWidth(), getHeight(), bg);
        Bitmap b = bitmap;
        if (b == null || b.isRecycled()) return;
        float scale = Math.min(getWidth() / (float) b.getWidth(), getHeight() / (float) b.getHeight());
        float dw = b.getWidth() * scale;
        float dh = b.getHeight() * scale;
        float left = (getWidth() - dw) / 2f;
        float top = (getHeight() - dh) / 2f;
        canvas.drawBitmap(b, null, new Rect((int) left, (int) top,
                (int) (left + dw), (int) (top + dh)), paint);
    }

    private Rect displayRect() {
        Bitmap b = bitmap;
        if (b == null) return new Rect(0, 0, getWidth(), getHeight());
        float scale = Math.min(getWidth() / (float) b.getWidth(), getHeight() / (float) b.getHeight());
        float dw = b.getWidth() * scale;
        float dh = b.getHeight() * scale;
        int left = (int) ((getWidth() - dw) / 2f);
        int top = (int) ((getHeight() - dh) / 2f);
        return new Rect(left, top, (int) (left + dw), (int) (top + dh));
    }

    private void sendPointer(int mask) {
        if (client == null) return;
        int gx = Math.max(0, Math.min(guestW - 1, Math.round(pointerX)));
        int gy = Math.max(0, Math.min(guestH - 1, Math.round(pointerY)));
        client.pointer(mask, gx, gy);
    }

    public void click(int mask) {
        sendPointer(mask);
        postDelayed(() -> sendPointer(0), 80);
    }

    private void clickAt(int mask) {
        sendPointer(mask);
        postDelayed(() -> sendPointer(0), 80);
    }

    public void scroll(int steps) {
        int button = steps > 0 ? 5 : 4;
        for (int i = 0; i < Math.abs(steps); i++) {
            sendPointer(button);
            postDelayed(() -> sendPointer(0), 30);
        }
    }

    public void sendKeysym(int keysym, boolean down) {
        if (client != null) client.key(down, keysym);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (bitmap == null && mode == MODE_DIRECT) return true;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                twoFinger = false;
                moved = false;
                downAt = System.currentTimeMillis();
                lastX = e.getX();
                lastY = e.getY();
                activePointer = e.getPointerId(0);
                if (mode == MODE_TRACKPAD) {
                    handler.postDelayed(longPress = () -> clickAt(1), 550);
                } else {
                    mapAbsolute(e.getX(), e.getY());
                    sendPointer(0);
                    handler.postDelayed(longPress = () -> clickAt(2), 550);
                }
                return true;
            case MotionEvent.ACTION_POINTER_DOWN:
                twoFinger = true;
                twoY = averageY(e);
                twoTapCandidate = System.currentTimeMillis() - downAt < 260 && !moved;
                if (longPress != null) handler.removeCallbacks(longPress);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (twoFinger && e.getPointerCount() >= 2) {
                    float y = averageY(e);
                    scrollAcc += twoY - y;
                    while (Math.abs(scrollAcc) > 28) {
                        int dir = scrollAcc > 0 ? 1 : -1;
                        scroll(dir);
                        scrollAcc -= dir * 28;
                    }
                    twoY = y;
                    twoTapCandidate = false;
                } else if (mode == MODE_TRACKPAD) {
                    float dx = e.getX() - lastX;
                    float dy = e.getY() - lastY;
                    if (Math.abs(dx) > 1 || Math.abs(dy) > 1) moved = true;
                    pointerX += dx * 1.6f;
                    pointerY += dy * 1.6f;
                    pointerX = Math.max(0, Math.min(guestW - 1, pointerX));
                    pointerY = Math.max(0, Math.min(guestH - 1, pointerY));
                    lastX = e.getX();
                    lastY = e.getY();
                    if (moved && longPress != null) handler.removeCallbacks(longPress);
                    sendPointer(0);
                } else {
                    if (Math.abs(e.getX() - lastX) > 4 || Math.abs(e.getY() - lastY) > 4) {
                        moved = true;
                        if (longPress != null) handler.removeCallbacks(longPress);
                    }
                    mapAbsolute(e.getX(), e.getY());
                    sendPointer(0);
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (longPress != null) handler.removeCallbacks(longPress);
                if (twoFinger) {
                    if (twoTapCandidate) click(2);
                } else if (!moved && System.currentTimeMillis() - downAt < 300) {
                    clickAt(1);
                }
                twoFinger = false;
                return true;
            case MotionEvent.ACTION_CANCEL:
                if (longPress != null) handler.removeCallbacks(longPress);
                sendPointer(0);
                return true;
            case MotionEvent.ACTION_POINTER_UP:
                return true;
            default:
                return true;
        }
    }

    private float averageY(MotionEvent e) {
        float sum = 0;
        for (int i = 0; i < e.getPointerCount(); i++) sum += e.getY(i);
        return sum / e.getPointerCount();
    }

    private void mapAbsolute(float x, float y) {
        Rect r = displayRect();
        float nx = (x - r.left) / (float) Math.max(1, r.width());
        float ny = (y - r.top) / (float) Math.max(1, r.height());
        pointerX = Math.max(0, Math.min(guestW - 1, nx * guestW));
        pointerY = Math.max(0, Math.min(guestH - 1, ny * guestH));
    }
}
