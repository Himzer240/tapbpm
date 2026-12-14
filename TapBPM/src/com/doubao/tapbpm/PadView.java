package com.doubao.tapbpm;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

/** 中间那个大圆拍击盘：按下就记一拍，跟着画涟漪 */
public class PadView extends View {

    public interface OnTap {
        void onTap();
    }

    private OnTap cb;
    private final Paint pFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pRing = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pArc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pPulse = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pBig = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pSub = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();

    private long pulseAt = 0;
    private float progress = 0f;
    private boolean pressed = false;
    private String subtitle = "连续拍，别停";
    private float dp = 1f;

    public PadView(Context c) {
        super(c);
        init();
    }

    private void init() {
        dp = getResources().getDisplayMetrics().density;
        pRing.setStyle(Paint.Style.STROKE);
        pRing.setStrokeWidth(2 * dp);
        pRing.setColor(Color.parseColor("#1E2E34"));
        pArc.setStyle(Paint.Style.STROKE);
        pArc.setStrokeWidth(4 * dp);
        pArc.setStrokeCap(Paint.Cap.ROUND);
        pArc.setColor(Color.parseColor("#5BD6A2"));
        pPulse.setStyle(Paint.Style.STROKE);
        pPulse.setStrokeWidth(2 * dp);
        pPulse.setColor(Color.parseColor("#5BD6A2"));
        pBig.setColor(Color.parseColor("#E8EEF1"));
        pBig.setTypeface(Typeface.DEFAULT_BOLD);
        pBig.setTextAlign(Paint.Align.CENTER);
        pSub.setColor(Color.parseColor("#6F7F88"));
        pSub.setTextAlign(Paint.Align.CENTER);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
    }

    public void setOnTap(OnTap l) {
        cb = l;
    }

    public void setSubtitle(String s) {
        subtitle = s == null ? "" : s;
        invalidate();
    }

    /** 0..1，攒够四拍就满圈 */
    public void setProgress(float p) {
        if (p < 0) p = 0;
        if (p > 1) p = 1;
        progress = p;
        invalidate();
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        super.onMeasure(wSpec, hSpec);
        int w = getMeasuredWidth();
        int h = getMeasuredHeight();
        int s = Math.min(w, h);
        if (s > 0) setMeasuredDimension(w, h);
    }

    @Override
    protected void onDraw(Canvas cv) {
        float w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f;
        float r = Math.min(w, h) / 2f - 12 * dp;
        if (r <= 0) return;

        float scale = pressed ? 0.975f : 1f;
        float rr = r * scale;

        pFill.setColor(Color.parseColor(pressed ? "#143038" : "#0F171B"));
        cv.drawCircle(cx, cy, rr, pFill);
        cv.drawCircle(cx, cy, rr, pRing);

        // 攒拍进度圈
        if (progress > 0.001f) {
            oval.set(cx - rr, cy - rr, cx + rr, cy + rr);
            cv.drawArc(oval, -90f, 360f * progress, false, pArc);
        }

        // 按下涟漪
        long now = System.currentTimeMillis();
        if (pulseAt > 0 && now - pulseAt < 320) {
            float t = (now - pulseAt) / 320f;
            pPulse.setAlpha((int) (110 * (1 - t)));
            cv.drawCircle(cx, cy, rr * (0.94f + 0.16f * t), pPulse);
            postInvalidateOnAnimation();
        }

        pBig.setTextSize(rr * 0.44f);
        cv.drawText("拍", cx, cy + rr * 0.14f, pBig);

        pSub.setTextSize(12 * dp);
        cv.drawText(subtitle, cx, cy + rr * 0.42f, pSub);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) {
            pressed = true;
            pulseAt = System.currentTimeMillis();
            performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            invalidate();
            if (cb != null) cb.onTap();
            return true;
        }
        if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
            pressed = false;
            invalidate();
            return true;
        }
        return true;
    }
}
