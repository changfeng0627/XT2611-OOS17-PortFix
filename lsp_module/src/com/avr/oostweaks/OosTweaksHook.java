package com.avr.oostweaks;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Typeface;
import android.os.BatteryManager;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.FileReader;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class OosTweaksHook implements IXposedHookLoadPackage {
    private static final String TAG = "[AvrOosTweaks] ";
    private static final String SELF_PKG = "com.avr.oostweaks";
    private static final String TECH_TV_TAG = "avr_actual_charge_tech_tv";
    private static XSharedPreferences sPrefs;

    static final class ChargeData {
        final int watt;
        final String protocol;
        ChargeData(int watt, String protocol) {
            this.watt = watt;
            this.protocol = protocol;
        }
    }

    private static XSharedPreferences prefs() {
        if (sPrefs == null) {
            sPrefs = new XSharedPreferences(SELF_PKG, MainActivity.PREF_NAME);
        }
        sPrefs.reload();
        return sPrefs;
    }

    private static boolean isUsbAutoPopupEnabled() {
        try { return prefs().getBoolean(MainActivity.KEY_USB_AUTO_POPUP, true); }
        catch (Throwable t) { return true; }
    }

    private static boolean isChargeWattageEnabled() {
        try { return prefs().getBoolean(MainActivity.KEY_CHARGE_WATTAGE, true); }
        catch (Throwable t) { return true; }
    }

    private static int getChargeSizeMode() {
        try { return prefs().getInt(MainActivity.KEY_CHARGE_SIZE, 1); }
        catch (Throwable t) { return 1; }
    }

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (SELF_PKG.equals(lpparam.packageName)) {
            try {
                XposedHelpers.findAndHookMethod(
                        "com.avr.oostweaks.MainActivity", lpparam.classLoader,
                        "isModuleActivated", XC_MethodReplacement.returnConstant(Boolean.TRUE));
            } catch (Throwable ignored) {}
            return;
        }

        if (!"com.android.systemui".equals(lpparam.packageName)) return;

        ClassLoader cl = lpparam.classLoader;
        hookChargeViews(cl);
        hookUsbAutoDialog(cl);
        XposedBridge.log(TAG + "v1.0.0 Loaded in SystemUI (live prefs enabled)");
    }

    private void hookUsbAutoDialog(ClassLoader cl) {
        String usbSvc = "com.oplus.systemui.usb.UsbService";
        if (XposedHelpers.findClassIfExists(usbSvc, cl) == null) return;
        try {
            XposedHelpers.findAndHookMethod(usbSvc, cl, "showUsbDialog", boolean.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (!isUsbAutoPopupEnabled()) return;
                    try {
                        boolean forceShow = Boolean.TRUE.equals(param.args[0]);
                        if (!forceShow) {
                            boolean hasShow = false;
                            try {
                                hasShow = XposedHelpers.getBooleanField(param.thisObject, "mHasShow");
                            } catch (Throwable ignored) {}
                            if (!hasShow) {
                                param.args[0] = Boolean.TRUE;
                            }
                        }
                    } catch (Throwable t) {
                        XposedBridge.log(TAG + "usb dialog hook error: " + t);
                    }
                }
            });
        } catch (Throwable t) {
            XposedBridge.log(TAG + "hook UsbService.showUsbDialog failed: " + t);
        }
    }

    private void hookChargeViews(ClassLoader cl) {
        Class<?> infoCls = XposedHelpers.findClassIfExists("com.oplus.charge.model.OplusChargeInfo", cl);
        if (infoCls == null) return;
        hookChargeView(cl, "com.oplus.charge.view.ChargeLevelAndLogoView", infoCls, true);
        hookChargeView(cl, "com.oplus.charge.view.FrameChargeLevelAndLogoView", infoCls, false);
    }

    private void hookChargeView(ClassLoader cl, String viewClass, Class<?> infoCls, boolean isWaterWaveView) {
        if (XposedHelpers.findClassIfExists(viewClass, cl) == null) return;
        try {
            XposedHelpers.findAndHookMethod(viewClass, cl, "updateChargeAnim", infoCls, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (!isChargeWattageEnabled()) return;
                    try {
                        Context ctx = (Context) XposedHelpers.callMethod(param.thisObject, "getContext");
                        Object info = param.args[0];
                        if (ctx == null || info == null) return;
                        ChargeData cd = computeWiredChargeData(ctx);
                        if (cd.watt > 0) {
                            String curW = (String) XposedHelpers.callMethod(info, "getChargeWattage");
                            if (parseIntSafe(curW, -1) <= 0) {
                                XposedHelpers.callMethod(info, "setChargeWattage", String.valueOf(cd.watt));
                                XposedHelpers.callMethod(info, "setChargeWattageOrigin", cd.watt);
                                XposedHelpers.callMethod(info, "setChargerTechnology", computeTech(cd.watt));
                            }
                        }
                    } catch (Throwable t) {
                        XposedBridge.log(TAG + "charge before error: " + t);
                    }
                }
            });

            XposedHelpers.findAndHookMethod(viewClass, cl, "updateChargeAnim", infoCls, new XC_MethodHook(XC_MethodHook.PRIORITY_LOWEST) {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    try {
                        Context ctx = (Context) XposedHelpers.callMethod(param.thisObject, "getContext");
                        if (ctx == null) return;
                        boolean enabled = isChargeWattageEnabled();
                        float density = ctx.getResources().getDisplayMetrics().density;

                        if (!enabled) {
                            hideInjectedTechView(param.thisObject);
                            return;
                        }

                        ChargeData cd = computeWiredChargeData(ctx);
                        int sizeMode = getChargeSizeMode();
                        float wattSp = (sizeMode == 0) ? 13.0f : (sizeMode == 2 ? 18.0f : 15.5f);
                        float techSp = (sizeMode == 0) ? 13.0f : (sizeMode == 2 ? 17.0f : 15.0f);
                        float minWdp = (sizeMode == 0) ? 58f : (sizeMode == 2 ? 78f : 68f);
                        float minHdp = (sizeMode == 0) ? 20f : (sizeMode == 2 ? 26f : 23f);

                        Object tvObj = XposedHelpers.getObjectField(param.thisObject, "chargeWattage");
                        if (tvObj instanceof TextView) {
                            TextView tv = (TextView) tvObj;
                            if (cd.watt > 0) {
                                tv.setText(cd.watt + "W");
                                if (isWaterWaveView) {
                                    tv.setTextColor(0xFF000000);
                                    tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, wattSp);
                                    tv.setTypeface(Typeface.defaultFromStyle(Typeface.BOLD));
                                    tv.setGravity(Gravity.CENTER);
                                    tv.setIncludeFontPadding(false);
                                    int padH = Math.round(13f * density);
                                    int padV = Math.round(3f * density);
                                    tv.setPadding(padH, padV, padH, padV);
                                    tv.setMinWidth(Math.round(minWdp * density));
                                    tv.setMinHeight(Math.round(minHdp * density));
                                    ViewGroup.LayoutParams lp = tv.getLayoutParams();
                                    if (lp != null) {
                                        lp.width = ViewGroup.LayoutParams.WRAP_CONTENT;
                                        lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                                        if (lp instanceof LinearLayout.LayoutParams) {
                                            ((LinearLayout.LayoutParams) lp).topMargin = Math.round(3f * density);
                                        }
                                        tv.setLayoutParams(lp);
                                    }
                                }
                                tv.setVisibility(View.VISIBLE);
                            } else {
                                tv.setVisibility(View.GONE);
                            }
                        }

                        if (isWaterWaveView) {
                            updateActualProtocolView(param.thisObject, ctx, cd, density, techSp);
                        }
                    } catch (Throwable t) {
                        XposedBridge.log(TAG + "charge after error: " + t);
                    }
                }
            });
        } catch (Throwable t) {
            XposedBridge.log(TAG + "hook failed for " + viewClass + ": " + t);
        }
    }

    private static void hideInjectedTechView(Object viewObj) {
        try {
            Object techLayObj = XposedHelpers.getObjectField(viewObj, "techWattageLayout");
            if (techLayObj instanceof LinearLayout) {
                View existing = ((LinearLayout) techLayObj).findViewWithTag(TECH_TV_TAG);
                if (existing != null) existing.setVisibility(View.GONE);
            }
        } catch (Throwable ignored) {}
    }

    private static void updateActualProtocolView(Object viewObj, Context ctx, ChargeData cd, float density, float techSp) {
        for (String field : new String[]{"iconTechWattageLayout", "iconTechWattageSubLayout"}) {
            try {
                Object lay = XposedHelpers.getObjectField(viewObj, field);
                if (lay instanceof View) {
                    View v = (View) lay;
                    ViewGroup.LayoutParams lp = v.getLayoutParams();
                    if (lp != null) {
                        lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                        v.setLayoutParams(lp);
                    }
                }
            } catch (Throwable ignored) {}
        }

        try {
            Object logoObj = XposedHelpers.getObjectField(viewObj, "chargeTechLogo");
            if (logoObj instanceof ImageView) ((ImageView) logoObj).setVisibility(View.GONE);
        } catch (Throwable ignored) {}

        Object techLayObj = XposedHelpers.getObjectField(viewObj, "techWattageLayout");
        if (!(techLayObj instanceof LinearLayout)) return;
        LinearLayout techLay = (LinearLayout) techLayObj;

        View existing = techLay.findViewWithTag(TECH_TV_TAG);
        TextView techTv;
        if (existing instanceof TextView) {
            techTv = (TextView) existing;
        } else {
            techTv = new TextView(ctx);
            techTv.setTag(TECH_TV_TAG);
            techTv.setTextColor(0xFFFFFFFF);
            techTv.setTypeface(Typeface.defaultFromStyle(Typeface.BOLD_ITALIC));
            techTv.setIncludeFontPadding(false);
            techTv.setLetterSpacing(0.03f);
            techTv.setGravity(Gravity.START);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = Math.round(1f * density);
            techTv.setLayoutParams(lp);
            techLay.addView(techTv, 0);
        }

        techTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, techSp);
        if (cd.watt > 0 && cd.protocol != null && !cd.protocol.isEmpty()) {
            techTv.setText(cd.protocol);
            techTv.setVisibility(View.VISIBLE);
            techLay.setVisibility(View.VISIBLE);
        } else {
            techTv.setVisibility(View.GONE);
        }
    }

    private static String readSysfs(String path) {
        try (BufferedReader br = new BufferedReader(new FileReader(path))) {
            String s = br.readLine();
            return s != null ? s.trim() : "";
        } catch (Throwable t) {
            return "";
        }
    }

    private static int parseIntSafe(String s, int def) {
        if (s == null || s.isEmpty()) return def;
        try { return Integer.parseInt(s.trim()); } catch (Throwable t) { return def; }
    }

    private static ChargeData computeWiredChargeData(Context ctx) {
        Intent bi = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (bi == null) return new ChargeData(-1, "");
        int plugged = bi.getIntExtra("plugged", 0);
        if (plugged != 1 && plugged != 2) return new ChargeData(-1, "");

        long maxV = bi.getIntExtra("max_charging_voltage", -1);
        long maxC = bi.getIntExtra("max_charging_current", -1);
        double w = (maxV > 0 && maxC > 0) ? ((double) maxV * (double) maxC) / 1.0e12 : 0.0;

        if (w < 1.0) {
            try {
                BatteryManager bm = (BatteryManager) ctx.getSystemService(Context.BATTERY_SERVICE);
                long curUa = bm != null ? Math.abs(bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)) : 0;
                long vMv = bi.getIntExtra("voltage", 0);
                if (curUa > 0 && vMv > 0) w = ((double) vMv * (double) curUa) / 1.0e9;
            } catch (Throwable ignored) {}
        }

        int watt = snapMotoWattage(w);
        if (watt <= 0) return new ChargeData(-1, "");
        return new ChargeData(watt, detectProtocol(plugged, maxV, maxC, watt));
    }

    private static int snapMotoWattage(double w) {
        if (w <= 0.5) return -1;
        if (w >= 84.0 && w <= 95.0) return 90;
        if (w >= 63.0 && w <= 72.0) return 68;
        if (w >= 42.0 && w <= 48.0) return 45;
        if (w >= 30.0 && w <= 36.0) return 33;
        if (w >= 25.0 && w <= 29.0) return 27;
        if (w >= 19.5 && w <= 22.0) return 20;
        if (w >= 17.0 && w < 19.5) return 18;
        int r = (int) Math.round(w);
        return r > 0 ? r : -1;
    }

    private static String detectProtocol(int plugged, long maxV, long maxC, int watt) {
        String usbType = readSysfs("/sys/class/power_supply/usb/usb_type");
        String rate = readSysfs("/sys/class/power_supply/battery/charge_rate");
        if (usbType.contains("[PD_PPS]")) return watt >= 60 ? "TurboPower PPS" : "PPS";
        if (usbType.contains("[PD]") || usbType.contains("[PD_DRP]")) return watt >= 60 ? "TurboPower PD" : "USB PD";
        if (usbType.contains("[DCP]")) return "DCP";
        if (usbType.contains("[CDP]")) return "CDP";
        if (usbType.contains("[SDP]")) return "USB";
        if ("Hyper".equalsIgnoreCase(rate) || "Turbo".equalsIgnoreCase(rate)) return watt >= 60 ? "TurboPower" : "PPS";
        if (plugged == 2) return "USB";
        if (watt >= 60) return "TurboPower";
        if (maxV > 5_200_000L && (maxV % 1_000_000L != 0 || (maxV != 9_000_000L && maxV != 12_000_000L && maxV != 15_000_000L && maxV != 20_000_000L))) {
            return "PPS";
        }
        if (maxV >= 9_000_000L || watt >= 15) return "USB PD";
        return "DCP";
    }

    private static int computeTech(int watt) {
        if (watt >= 30) return 3;
        if (watt >= 18) return 2;
        return 0;
    }
}
