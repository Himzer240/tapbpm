package com.doubao.tapbpm;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** 拍击测速：跟着心里的速度拍几下，算出 BPM */
public class TapActivity extends Activity {

    private float d;

    private TextView txtBpm, txtUnit, txtTerm, txtHint;
    private TextView valCount, valGap, valHalf;
    private PadView pad;

    private final List<Long> taps = new ArrayList<>();
    private double bpm = 0;
    private double intervalMs = 0;
    private int lastGroup = 0;   // 上一组拍了几拍（停手后还要显示）

    private static final int NEED = 4;   // 攒够 4 拍算一组完整

    private final Handler h = new Handler(Looper.getMainLooper());

    private final Runnable idle = new Runnable() {
        @Override
        public void run() {
            if (!taps.isEmpty() && taps.size() >= 2) {
                // 停手：结果留在屏幕上，内部清空，下一拍开始新一组
                lastGroup = taps.size();
                taps.clear();
                txtHint.setText("已停手 · 这组结果留着，再拍就重新算");
                pad.setProgress(1f);
                pad.setSubtitle("再拍就开始新的一组");
            }
            h.postDelayed(this, 250);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        d = getResources().getDisplayMetrics().density;

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#0B0F12"));
        root.addView(buildPage());
        setContentView(root);

        refresh();
        h.postDelayed(idle, 250);
    }

    @Override
    protected void onDestroy() {
        h.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private View buildPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        int p = (int) (20 * d);
        page.setPadding(p, (int) (30 * d), p, (int) (22 * d));

        // 顶栏
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText("拍击测速");
        title.setTextSize(24);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.parseColor("#F2F6F8"));
        head.addView(title, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView upd = new TextView(this);
        upd.setText("检查更新");
        upd.setTextSize(13);
        upd.setTextColor(Color.parseColor("#5BA8D6"));
        upd.setPadding((int) (10 * d), (int) (10 * d), 0, (int) (10 * d));
        upd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                UpdateChecker.prompt(TapActivity.this);
            }
        });
        head.addView(upd);
        page.addView(head, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, (int) (46 * d)));

        // BPM 大数字
        LinearLayout numRow = new LinearLayout(this);
        numRow.setOrientation(LinearLayout.HORIZONTAL);
        numRow.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        numRow.setPadding(0, (int) (4 * d), 0, 0);

        txtBpm = new TextView(this);
        txtBpm.setText("--");
        txtBpm.setTextSize(76);
        txtBpm.setTypeface(Typeface.DEFAULT_BOLD);
        txtBpm.setTextColor(Color.parseColor("#F2F6F8"));
        txtBpm.setIncludeFontPadding(false);
        numRow.addView(txtBpm);

        txtUnit = new TextView(this);
        txtUnit.setText(" BPM");
        txtUnit.setTextSize(15);
        txtUnit.setTextColor(Color.parseColor("#6F7F88"));
        txtUnit.setTypeface(Typeface.DEFAULT_BOLD);
        txtUnit.setPadding(0, 0, 0, (int) (16 * d));
        numRow.addView(txtUnit);
        page.addView(numRow);

        txtTerm = new TextView(this);
        txtTerm.setText("跟着心里的速度拍");
        txtTerm.setTextSize(15);
        txtTerm.setTextColor(Color.parseColor("#5BD6A2"));
        txtTerm.setGravity(Gravity.CENTER);
        page.addView(txtTerm);

        // 拍击盘
        pad = new PadView(this);
        pad.setOnTap(new PadView.OnTap() {
            @Override
            public void onTap() {
                onBeat();
            }
        });
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        plp.topMargin = (int) (10 * d);
        plp.bottomMargin = (int) (8 * d);
        page.addView(pad, plp);

        txtHint = new TextView(this);
        txtHint.setText("至少拍 4 下，越多越准。停手 2.5 秒算一组。");
        txtHint.setTextSize(12);
        txtHint.setTextColor(Color.parseColor("#5F6E76"));
        txtHint.setGravity(Gravity.CENTER);
        txtHint.setLineSpacing(0, 1.3f);
        txtHint.setPadding(0, 0, 0, (int) (12 * d));
        page.addView(txtHint);

        // 三格数据
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        GradientDrawable card = new GradientDrawable();
        card.setColor(Color.parseColor("#101A1E"));
        card.setCornerRadius(14 * d);
        row.setBackground(card);
        row.setPadding((int) (6 * d), (int) (12 * d), (int) (6 * d), (int) (12 * d));
        row.addView(cell("本组拍数", "0"), weightCell());
        row.addView(cell("平均间隔 ms", "--"), weightCell());
        row.addView(cell("半速 / 双倍", "— / —"), weightCell());
        page.addView(row, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        // 按钮
        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.setPadding(0, (int) (14 * d), 0, 0);

        Button reset = new Button(this);
        reset.setText("重新开始");
        reset.setAllCaps(false);
        reset.setTextSize(15);
        reset.setTextColor(Color.parseColor("#E8EEF1"));
        reset.setBackground(round("#1B252B"));
        reset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                doReset();
            }
        });
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, (int) (50 * d), 1f);
        blp.rightMargin = (int) (10 * d);
        btns.addView(reset, blp);

        Button copy = new Button(this);
        copy.setText("复制 BPM");
        copy.setAllCaps(false);
        copy.setTextSize(15);
        copy.setTextColor(Color.WHITE);
        copy.setBackground(round("#1098AD"));
        copy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (bpm <= 0) {
                    Toast.makeText(TapActivity.this, "还没测出来", Toast.LENGTH_SHORT).show();
                    return;
                }
                String v2 = String.valueOf(Math.round(bpm));
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("BPM", v2));
                Toast.makeText(TapActivity.this, "已复制 " + v2, Toast.LENGTH_SHORT).show();
            }
        });
        btns.addView(copy, new LinearLayout.LayoutParams(0, (int) (50 * d), 1f));
        page.addView(btns);

        return page;
    }

    private LinearLayout.LayoutParams weightCell() {
        return new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
    }

    private View cell(String label, String value) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER);

        TextView l = new TextView(this);
        l.setText(label);
        l.setTextSize(11);
        l.setTextColor(Color.parseColor("#5F6E76"));
        l.setGravity(Gravity.CENTER);
        c.addView(l);

        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(15);
        v.setTextColor(Color.parseColor("#E8EEF1"));
        v.setGravity(Gravity.CENTER);
        v.setPadding(0, (int) (4 * d), 0, 0);
        c.addView(v);

        if (label.equals("本组拍数")) valCount = v;
        else if (label.equals("平均间隔 ms")) valGap = v;
        else valHalf = v;
        return c;
    }

    private GradientDrawable round(String color) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.parseColor(color));
        g.setCornerRadius(14 * d);
        return g;
    }

    // ---------------- 核心计算 ----------------

    private void onBeat() {
        long now = System.currentTimeMillis();
        if (!taps.isEmpty() && now - taps.get(taps.size() - 1) > 2500) taps.clear();
        taps.add(now);
        if (taps.size() > 17) taps.remove(0);
        compute();
        int n = taps.size();
        if (n < 2) {
            txtHint.setText(String.format(Locale.CHINA, "第 1 下 · 再拍 %d 下出数字", NEED - 1));
        } else if (n < NEED) {
            txtHint.setText(String.format(Locale.CHINA,
                    "第 %d 下 · 已有 %d 个间隔，再拍 %d 下最稳", n, n - 1, NEED - n));
        }
        refresh();
    }

    private void compute() {
        // 只有一拍时不做任何改动：屏幕上原来的结果留在那儿，
        // 等第二拍落下再覆盖。不然每开新一组数字都会瞬间变 --
        if (taps.size() < 2) return;
        List<Double> diffs = new ArrayList<>();
        for (int i = 1; i < taps.size(); i++) {
            double g = taps.get(i) - taps.get(i - 1);
            if (g >= 220 && g <= 2200) diffs.add(g);
        }
        if (diffs.isEmpty()) {
            for (int i = 1; i < taps.size(); i++) {
                diffs.add((double) (taps.get(i) - taps.get(i - 1)));
            }
        }
        if (diffs.isEmpty()) return;
        // 用中位数当基准，再把离群的那几拍剔掉，最后取平均
        List<Double> sorted = new ArrayList<>(diffs);
        Collections.sort(sorted);
        double median = sorted.get(sorted.size() / 2);
        double sum = 0;
        int n = 0;
        for (double g : diffs) {
            if (Math.abs(g - median) <= median * 0.18) {
                sum += g;
                n++;
            }
        }
        if (n == 0) {
            sum = median;
            n = 1;
        }
        intervalMs = sum / n;
        bpm = 60000.0 / intervalMs;
        lastGroup = taps.size();
    }

    private void doReset() {
        taps.clear();
        bpm = 0;
        intervalMs = 0;
        lastGroup = 0;
        txtHint.setText("至少拍 4 下，越多越准。停手 2.5 秒算一组。");
        refresh();
    }

    private void refresh() {
        txtBpm.setText(fmt(bpm));

        if (bpm <= 0) {
            txtTerm.setText("跟着心里的速度拍");
            pad.setSubtitle("连续拍，别停");
        } else {
            txtTerm.setText(termOf(bpm));
            if (taps.size() >= 2) {
                pad.setSubtitle("本组第 " + taps.size() + " 拍");
            } else if (taps.size() == 1) {
                pad.setSubtitle("新的一组 · 接着拍");
            } else {
                pad.setSubtitle("停手了 · 结果留在这儿");
            }
        }

        // 进度圈只跟「这一组拍够没有」走，跟有没有出数字无关
        int inGroup = taps.isEmpty() ? lastGroup : taps.size();
        pad.setProgress(Math.min(1f, inGroup / (float) NEED));

        valCount.setText(String.valueOf(inGroup));
        valGap.setText(intervalMs <= 0 ? "--" : String.format(Locale.CHINA, "%.0f", intervalMs));
        valHalf.setText(bpm <= 0 ? "—" : String.format(Locale.CHINA, "%.0f / %.0f",
                bpm / 2, bpm * 2));

        if (taps.size() >= NEED) {
            txtHint.setText("够 " + NEED + " 拍了，可以复制；继续拍只会更稳。");
        }
    }

    private String fmt(double v) {
        if (v <= 0) return "--";
        if (Math.abs(v - Math.round(v)) < 0.05) return String.valueOf(Math.round(v));
        return String.format(Locale.CHINA, "%.1f", v);
    }

    private String termOf(double v) {
        if (v < 41) return "极慢 · Grave";
        if (v < 61) return "广板 · Largo";
        if (v < 67) return "小广板 · Larghetto";
        if (v < 77) return "柔板 · Adagio";
        if (v < 109) return "行板 · Andante";
        if (v < 121) return "中板 · Moderato";
        if (v < 157) return "快板 · Allegro";
        if (v < 177) return "活板 · Vivace";
        return "急板 · Presto";
    }
}
