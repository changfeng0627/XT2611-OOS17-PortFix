package com.avr.oostweaks;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import io.github.libxposed.service.XposedService;
import io.github.libxposed.service.XposedServiceHelper;

public class MainActivity extends Activity {
    public static final String PREF_NAME = "avr_oos_tweaks";
    public static final String KEY_MINI_FIX = "mini_window_fix";
    public static final String KEY_PANORAMIC_AOD = "panoramic_aod_enable";
    public static final String KEY_USB_AUTO_POPUP = "usb_auto_popup";
    public static final String KEY_CHARGE_WATTAGE = "charge_wattage_enable";
    public static final String KEY_CHARGE_SIZE = "charge_wattage_size";

    private float density;
    private volatile SharedPreferences prefs;
    private boolean isDark;

    private LinearLayout statusCard;
    private TextView statusTitle;
    private TextView statusDesc;
    private Switch miniSwitch;
    private Switch panoramicSwitch;
    private Switch usbSwitch;
    private Switch chgSwitch;
    private LinearLayout sizeContainer;
    private int[] selectedSize;
    private Runnable refreshChips;
    private boolean updatingUi;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        density = getResources().getDisplayMetrics().density;
        prefs = getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);

        isDark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;

        int bgColor = resolveSysColor(isDark ? "system_neutral1_900" : "system_neutral1_50",
                isDark ? 0xFF111318 : 0xFFF5F6FA);
        int cardColor = resolveSysColor(isDark ? "system_neutral1_800" : "system_neutral1_0",
                isDark ? 0xFF1C1F26 : 0xFFFFFFFF);
        int textPrimary = isDark ? 0xFFF2F4F8 : 0xFF14171F;
        int textSecondary = isDark ? 0xFF9BA3B4 : 0xFF636B7B;
        int dividerColor = isDark ? 0x18FFFFFF : 0x12000000;
        int accent = resolveSysColor(isDark ? "system_accent1_200" : "system_accent1_600",
                isDark ? 0xFF8AB4F8 : 0xFF1A73E8);
        int accentContainer = resolveSysColor(isDark ? "system_accent1_800" : "system_accent1_100",
                isDark ? 0xFF1E3A5F : 0xFFE3F0FF);
        int onAccentContainer = resolveSysColor(isDark ? "system_accent1_100" : "system_accent1_800",
                isDark ? 0xFFDCEBFF : 0xFF0E3C75);

        Window win = getWindow();
        if (win != null) {
            win.setDecorFitsSystemWindows(false);
            win.setStatusBarColor(0x00000000);
            win.setNavigationBarColor(0x00000000);
            if (!isDark) {
                win.getDecorView().setSystemUiVisibility(
                        View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
            }
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(bgColor);

        final LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        final int padH = dp(18);
        root.setPadding(padH, dp(42), padH, dp(32));
        scroll.setOnApplyWindowInsetsListener((v, insets) -> {
            root.setPadding(padH, insets.getSystemWindowInsetTop() + dp(18),
                    padH, insets.getSystemWindowInsetBottom() + dp(28));
            return insets;
        });

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);

        TextView title = new TextView(this);
        title.setText("AVR OOS 增强");
        title.setTextColor(textPrimary);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        titleCol.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("XT2611-1 · OxygenOS 17 系统界面扩展 (API 102)");
        subtitle.setTextColor(textSecondary);
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = dp(4);
        titleCol.addView(subtitle, subLp);

        topBar.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final ImageView restartBtn = new ImageView(this);
        int iconRes = getResources().getIdentifier("ic_restart", "drawable", "com.avr.oostweaks");
        if (iconRes != 0) restartBtn.setImageResource(iconRes);
        restartBtn.setColorFilter(textPrimary, PorterDuff.Mode.SRC_IN);
        restartBtn.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        restartBtn.setPadding(dp(10), dp(10), dp(10), dp(10));
        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setColor(isDark ? 0x18FFFFFF : 0x0C000000);
        btnBg.setCornerRadius(dp(22));
        restartBtn.setBackground(btnBg);
        restartBtn.setClickable(true);
        restartBtn.setFocusable(true);
        restartBtn.setOnClickListener(v -> showRestartMenu(restartBtn, cardColor, textPrimary, isDark));
        topBar.addView(restartBtn, new LinearLayout.LayoutParams(dp(44), dp(44)));

        LinearLayout.LayoutParams tbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tbLp.bottomMargin = dp(18);
        root.addView(topBar, tbLp);

        statusCard = makeCard(isDark ? 0xFF332615 : 0xFFFFF3DF, 22);
        statusCard.setPadding(dp(18), dp(16), dp(18), dp(16));

        statusTitle = new TextView(this);
        statusTitle.setText("○ 等待在 LSPosed 启用");
        statusTitle.setTextColor(isDark ? 0xFFFFC971 : 0xFFB06000);
        statusTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        statusTitle.setTypeface(Typeface.defaultFromStyle(Typeface.BOLD));
        statusCard.addView(statusTitle);

        statusDesc = new TextView(this);
        statusDesc.setText("请在 LSPosed 管理器中启用本模块并勾选「系统界面」，再重启系统界面即可。");
        statusDesc.setTextColor(isDark ? 0xCCFFFFFF : 0xB3000000);
        statusDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        statusDesc.setLineSpacing(dp(2), 1.0f);
        LinearLayout.LayoutParams sdLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sdLp.topMargin = dp(5);
        statusCard.addView(statusDesc, sdLp);
        root.addView(statusCard, cardLp(0, 18));

        root.addView(makeSectionLabel("连接与交互", accent));
        LinearLayout usbCard = makeCard(cardColor, 22);
        Switch[] usbHolder = new Switch[1];
        usbCard.addView(makeSwitchRow(
                "连接电脑自动弹出「USB 用于」",
                "绕过氧OS 海外版区域屏蔽，插入电脑自动弹出文件传输选择框",
                prefs.getBoolean(KEY_USB_AUTO_POPUP, true),
                textPrimary, textSecondary, accent, isDark, usbHolder,
                checked -> {
                    if (!updatingUi && prefs != null) {
                        prefs.edit().putBoolean(KEY_USB_AUTO_POPUP, checked).apply();
                    }
                }
        ));
        usbSwitch = usbHolder[0];
        root.addView(usbCard, cardLp(8, 18));

        root.addView(makeSectionLabel("迷你小窗", accent));
        LinearLayout miniCard = makeCard(cardColor, 22);
        Switch[] miniHolder = new Switch[1];
        miniCard.addView(makeSwitchRow(
                "修复切换应用时小窗闪放大",
                "切换应用、进入多任务时保持迷你小窗的大小与位置；仅适用于 102 系统",
                prefs.getBoolean(KEY_MINI_FIX, true),
                textPrimary, textSecondary, accent, isDark, miniHolder,
                checked -> { if (!updatingUi && prefs != null) prefs.edit().putBoolean(KEY_MINI_FIX, checked).apply(); }
        ));
        miniSwitch = miniHolder[0];
        miniSwitch.setEnabled(false);
        root.addView(miniCard, cardLp(8, 18));

        root.addView(makeSectionLabel("息屏显示", accent));
        LinearLayout aodCard = makeCard(cardColor, 22);
        Switch[] aodHolder = new Switch[1];
        aodCard.addView(makeSwitchRow(
                "解锁全景息屏",
                "补齐欧加私有屏幕能力查询，恢复系统「息屏 → 全景息屏」入口（切换后需点右上角重启系统界面生效；建议配合智能显示）",
                prefs.getBoolean(KEY_PANORAMIC_AOD, true),
                textPrimary, textSecondary, accent, isDark, aodHolder,
                checked -> { if (!updatingUi && prefs != null) prefs.edit().putBoolean(KEY_PANORAMIC_AOD, checked).apply(); }
        ));
        panoramicSwitch = aodHolder[0];
        panoramicSwitch.setEnabled(false);
        root.addView(aodCard, cardLp(8, 18));

        root.addView(makeSectionLabel("锁屏充电动画", accent));
        LinearLayout chgCard = makeCard(cardColor, 22);
        sizeContainer = new LinearLayout(this);
        sizeContainer.setOrientation(LinearLayout.VERTICAL);

        boolean chgOn = prefs.getBoolean(KEY_CHARGE_WATTAGE, true);
        Switch[] chgHolder = new Switch[1];
        chgCard.addView(makeSwitchRow(
                "显示实际充电协议与功率",
                "对标 XT2611-1 最高 90W 有线快充，自动识别 TurboPower / PPS / PD",
                chgOn,
                textPrimary, textSecondary, accent, isDark, chgHolder,
                checked -> {
                    if (!updatingUi && prefs != null) {
                        prefs.edit().putBoolean(KEY_CHARGE_WATTAGE, checked).apply();
                    }
                    sizeContainer.setAlpha(checked ? 1.0f : 0.45f);
                }
        ));
        chgSwitch = chgHolder[0];

        View div = new View(this);
        div.setBackgroundColor(dividerColor);
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
        divLp.setMargins(dp(18), 0, dp(18), 0);
        chgCard.addView(div, divLp);

        sizeContainer.setPadding(dp(18), dp(14), dp(18), dp(16));
        sizeContainer.setAlpha(chgOn ? 1.0f : 0.45f);
        TextView sizeLabel = new TextView(this);
        sizeLabel.setText("功率文字大小");
        sizeLabel.setTextColor(textPrimary);
        sizeLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        sizeLabel.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        sizeContainer.addView(sizeLabel);

        LinearLayout chipsRow = new LinearLayout(this);
        chipsRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams crLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        crLp.topMargin = dp(10);

        final String[] labels = new String[]{"标准", "偏大（推荐）", "大号"};
        final TextView[] chips = new TextView[3];
        selectedSize = new int[]{prefs.getInt(KEY_CHARGE_SIZE, 1)};

        refreshChips = () -> {
            for (int i = 0; i < 3; i++) {
                boolean isSel = (i == selectedSize[0]);
                GradientDrawable bg = new GradientDrawable();
                bg.setCornerRadius(dp(14));
                bg.setColor(isSel ? accentContainer : (isDark ? 0xFF282C35 : 0xFFF0F2F7));
                if (isSel) bg.setStroke(dp(1), accent);
                chips[i].setBackground(bg);
                chips[i].setTextColor(isSel ? onAccentContainer : textSecondary);
                chips[i].setTypeface(Typeface.defaultFromStyle(isSel ? Typeface.BOLD : Typeface.NORMAL));
            }
        };

        for (int i = 0; i < 3; i++) {
            final int idx = i;
            TextView chip = new TextView(this);
            chip.setText(labels[i]);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(8), dp(9), dp(8), dp(9));
            chip.setClickable(true);
            chip.setFocusable(true);
            chip.setOnClickListener(v -> {
                selectedSize[0] = idx;
                if (prefs != null) {
                    prefs.edit().putInt(KEY_CHARGE_SIZE, idx).apply();
                }
                refreshChips.run();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.leftMargin = dp(8);
            chips[i] = chip;
            chipsRow.addView(chip, lp);
        }
        refreshChips.run();
        sizeContainer.addView(chipsRow, crLp);
        chgCard.addView(sizeContainer);
        root.addView(chgCard, cardLp(8, 22));

        TextView footer = new TextView(this);
        footer.setText("v2.2.0 · Modern Xposed API 102 · 仅作用于系统界面");
        footer.setTextColor(textSecondary);
        footer.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        footer.setGravity(Gravity.CENTER);
        root.addView(footer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        scroll.addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);

        try {
            XposedServiceHelper.registerListener(new XposedServiceHelper.OnServiceListener() {
                @Override
                public void onServiceBind(XposedService service) {
                    SharedPreferences remote = null;
                    try {
                        remote = service.getRemotePreferences(PREF_NAME);
                    } catch (Throwable ignored) {}
                    final SharedPreferences rp = remote;
                    final String fwInfo = service.getFrameworkName() + " " + service.getFrameworkVersion()
                            + " (API " + service.getApiVersion() + ")";
                    runOnUiThread(() -> {
                        if (rp != null) prefs = rp;
                        applyActiveState(rp != null, fwInfo);
                        syncUiFromPrefs();
                    });
                }

                @Override
                public void onServiceDied(XposedService service) {
                    runOnUiThread(() -> applyActiveState(false, null));
                }
            });
        } catch (Throwable ignored) {}
    }

    private void applyActiveState(boolean active, String fwInfo) {
        if (miniSwitch != null) miniSwitch.setEnabled(active);
        if (panoramicSwitch != null) panoramicSwitch.setEnabled(active);
        int statusBg = active ? (isDark ? 0xFF162D22 : 0xFFE6F6EC) : (isDark ? 0xFF332615 : 0xFFFFF3DF);
        int statusFg = active ? (isDark ? 0xFF6EE7A8 : 0xFF137333) : (isDark ? 0xFFFFC971 : 0xFFB06000);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(statusBg);
        bg.setCornerRadius(dp(22));
        statusCard.setBackground(bg);
        statusTitle.setText(active ? "● 模块已激活（API 102）" : "○ 等待在 LSPosed 启用");
        statusTitle.setTextColor(statusFg);
        statusDesc.setText(active
                ? "已连接 " + fwInfo + "，配置通过 RemotePreferences 实时同步，无需重启。"
                : "请在 LSPosed 管理器中启用本模块并勾选「系统界面」，再重启系统界面即可。");
    }

    private void syncUiFromPrefs() {
        if (prefs == null) return;
        updatingUi = true;
        try {
            if (miniSwitch != null) miniSwitch.setChecked(prefs.getBoolean(KEY_MINI_FIX, true));
            if (panoramicSwitch != null) panoramicSwitch.setChecked(prefs.getBoolean(KEY_PANORAMIC_AOD, true));
            if (usbSwitch != null) usbSwitch.setChecked(prefs.getBoolean(KEY_USB_AUTO_POPUP, true));
            boolean chgOn = prefs.getBoolean(KEY_CHARGE_WATTAGE, true);
            if (chgSwitch != null) chgSwitch.setChecked(chgOn);
            if (sizeContainer != null) sizeContainer.setAlpha(chgOn ? 1.0f : 0.45f);
            if (selectedSize != null && refreshChips != null) {
                selectedSize[0] = prefs.getInt(KEY_CHARGE_SIZE, 1);
                refreshChips.run();
            }
        } finally {
            updatingUi = false;
        }
    }

    interface BoolCallback { void onChanged(boolean value); }

    private LinearLayout makeCard(int bgColor, int radiusDp) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(bgColor);
        bg.setCornerRadius(dp(radiusDp));
        card.setBackground(bg);
        return card;
    }

    private LinearLayout.LayoutParams cardLp(int topDp, int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(topDp);
        lp.bottomMargin = dp(bottomDp);
        return lp;
    }

    private TextView makeSectionLabel(String text, int accentColor) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(accentColor);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        tv.setTypeface(Typeface.defaultFromStyle(Typeface.BOLD));
        tv.setPadding(dp(6), 0, 0, 0);
        return tv;
    }

    private LinearLayout makeSwitchRow(String titleText, String descText, boolean initVal,
                                       int textPrimary, int textSecondary, int accent, boolean isDark,
                                       Switch[] outSwitch, BoolCallback cb) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(18), dp(16), dp(16), dp(16));
        row.setClickable(true);
        row.setFocusable(true);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(titleText);
        tvTitle.setTextColor(textPrimary);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        tvTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        textCol.addView(tvTitle);

        TextView tvDesc = new TextView(this);
        tvDesc.setText(descText);
        tvDesc.setTextColor(textSecondary);
        tvDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tvDesc.setLineSpacing(dp(2), 1.0f);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dLp.topMargin = dp(3);
        textCol.addView(tvDesc, dLp);

        LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        colLp.rightMargin = dp(12);
        row.addView(textCol, colLp);

        final Switch sw = new Switch(this);
        sw.setChecked(initVal);
        int[][] states = new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}};
        sw.setThumbTintList(new ColorStateList(states, new int[]{0xFFFFFFFF, isDark ? 0xFFCFD6E4 : 0xFFFFFFFF}));
        sw.setTrackTintList(new ColorStateList(states, new int[]{accent, isDark ? 0xFF4A5262 : 0xFFC5CBD8}));
        sw.setOnCheckedChangeListener((b, isChecked) -> cb.onChanged(isChecked));
        row.addView(sw);
        if (outSwitch != null && outSwitch.length > 0) outSwitch[0] = sw;

        row.setOnClickListener(v -> { if (sw.isEnabled()) sw.setChecked(!sw.isChecked()); });
        return row;
    }

    private int resolveSysColor(String name, int fallback) {
        try {
            Resources res = getResources();
            int id = res.getIdentifier(name, "color", "android");
            if (id != 0) return getColor(id);
        } catch (Throwable ignored) {}
        return fallback;
    }

    private void showRestartMenu(View anchor, int surfaceColor, int textPrimary, boolean isDark) {
        LinearLayout menu = new LinearLayout(this);
        menu.setOrientation(LinearLayout.VERTICAL);
        menu.setPadding(dp(6), dp(8), dp(6), dp(8));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(surfaceColor);
        bg.setCornerRadius(dp(18));
        bg.setStroke(dp(1), isDark ? 0x22FFFFFF : 0x14000000);
        menu.setBackground(bg);

        final PopupWindow popup = new PopupWindow(
                menu, dp(186), ViewGroup.LayoutParams.WRAP_CONTENT, true);
        popup.setElevation(dp(10));
        popup.setOutsideTouchable(true);

        menu.addView(makeMenuItem("重启系统界面", textPrimary, () -> {
            popup.dismiss();
            runRootCmd("pkill -f com.android.systemui", "正在重启系统界面...");
        }));
        menu.addView(makeMenuItem("重启手机", textPrimary, () -> {
            popup.dismiss();
            new AlertDialog.Builder(this)
                    .setTitle("确认重启手机？")
                    .setMessage("即将立即重启设备。")
                    .setPositiveButton("重启", (d, w) -> runRootCmd("reboot", "正在重启设备..."))
                    .setNegativeButton("取消", null)
                    .show();
        }));

        popup.showAsDropDown(anchor, 0, dp(8), Gravity.END);
    }

    private TextView makeMenuItem(String label, int textColor, Runnable action) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(textColor);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        tv.setPadding(dp(16), dp(13), dp(16), dp(13));
        tv.setClickable(true);
        tv.setFocusable(true);
        tv.setOnClickListener(v -> action.run());
        return tv;
    }

    private void runRootCmd(final String cmd, final String toastMsg) {
        Toast.makeText(this, toastMsg, Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try {
                Process p = Runtime.getRuntime().exec(new String[]{"su", "-c", cmd});
                int rc = p.waitFor();
                if (rc != 0) {
                    runOnUiThread(() -> Toast.makeText(MainActivity.this,
                            "需要 Root 权限（请在 KernelSU/Magisk 中授予）", Toast.LENGTH_SHORT).show());
                }
            } catch (Throwable t) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this,
                        "执行失败，请授予 Root 权限", Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    private int dp(int v) {
        return Math.round(v * density);
    }
}
