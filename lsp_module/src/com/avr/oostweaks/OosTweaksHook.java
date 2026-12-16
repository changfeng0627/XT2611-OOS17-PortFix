package com.avr.oostweaks;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.BatteryManager;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.FileReader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

import io.github.libxposed.api.XposedModule;

public class OosTweaksHook extends XposedModule {
    private static final String LOG_TAG = "AvrOosTweaks";
    private static final String TECH_TV_TAG = "avr_actual_charge_tech_tv";
    private volatile SharedPreferences mPrefs;
    private final SharedPreferences.OnSharedPreferenceChangeListener prefsListener = (p, key) -> {
        if (key == null || MainActivity.KEY_MINI_FIX.equals(key))
            android.util.Log.i("AvrFlexFix", "Mini preference changed: " + p.getBoolean(MainActivity.KEY_MINI_FIX, true));
        if (key == null || MainActivity.KEY_PANORAMIC_AOD.equals(key))
            android.util.Log.i("AvrPanoramicAod", "Panoramic AOD preference changed: " + p.getBoolean(MainActivity.KEY_PANORAMIC_AOD, true));
    };
    private ClassLoader uiClassLoader;

    public OosTweaksHook() {
        super();
    }

    static final class ChargeData {
        final int watt;
        final String protocol;
        ChargeData(int watt, String protocol) {
            this.watt = watt;
            this.protocol = protocol;
        }
    }

    private SharedPreferences prefs() {
        SharedPreferences p = mPrefs;
        if (p == null) {
            try {
                p = getRemotePreferences(MainActivity.PREF_NAME);
                p.registerOnSharedPreferenceChangeListener(prefsListener);
                android.util.Log.i("AvrFlexFix", "Preferences connected: " + p.getClass().getName()
                        + " mini=" + p.getBoolean(MainActivity.KEY_MINI_FIX, true));
                mPrefs = p;
            } catch (Throwable ignored) {}
        }
        return p;
    }

    private boolean isUsbAutoPopupEnabled() {
        try {
            SharedPreferences p = prefs();
            return p == null || p.getBoolean(MainActivity.KEY_USB_AUTO_POPUP, true);
        } catch (Throwable t) {
            return true;
        }
    }

    private boolean isChargeWattageEnabled() {
        try {
            SharedPreferences p = prefs();
            return p == null || p.getBoolean(MainActivity.KEY_CHARGE_WATTAGE, true);
        } catch (Throwable t) {
            return true;
        }
    }

    private int getChargeSizeMode() {
        try {
            SharedPreferences p = prefs();
            return p != null ? p.getInt(MainActivity.KEY_CHARGE_SIZE, 1) : 1;
        } catch (Throwable t) {
            return 1;
        }
    }

    @Override
    public void onPackageReady(PackageReadyParam param) {
        if (!"com.android.systemui".equals(param.getPackageName())) return;
        ClassLoader cl = param.getClassLoader();
        uiClassLoader = cl;
        hookStableMiniWindowFix(cl);
        hookPanoramicAod(cl);
        hookChargeViews(cl);
        hookUsbAutoDialog(cl);
        log(Log.INFO, LOG_TAG, "v2.2.0 (API 102) Loaded in SystemUI");
    }

    @Override
    public boolean onHotReloading(HotReloadingParam param) {
        SharedPreferences p = mPrefs;
        if (p != null) p.unregisterOnSharedPreferenceChangeListener(prefsListener);
        param.setSavedInstanceState(uiClassLoader);
        return true;
    }

    @Override
    public void onHotReloaded(HotReloadedParam param) {
        super.onHotReloaded(param);
        Object saved=param.getSavedInstanceState();
        if(!(saved instanceof ClassLoader))return;
        ClassLoader cl=(ClassLoader)saved;uiClassLoader=cl;
        hookStableMiniWindowFix(cl);
        hookPanoramicAod(cl);
        hookChargeViews(cl);
        hookUsbAutoDialog(cl);
        android.util.Log.i("AvrFlexFix", "v2.2.0 hot reload completed");
    }

    private void hookUsbAutoDialog(ClassLoader cl) {
        Class<?> usbCls = findClass(cl, "com.oplus.systemui.usb.UsbService");
        if (usbCls == null) return;
        Method m = findMethod(usbCls, "showUsbDialog", boolean.class);
        if (m == null) return;
        try {
            hook(m).intercept(chain -> {
                if (isUsbAutoPopupEnabled()) {
                    try {
                        boolean forceShow = Boolean.TRUE.equals(chain.getArg(0));
                        if (!forceShow && !getBooleanField(chain.getThisObject(), "mHasShow")) {
                            return chain.proceed(new Object[]{Boolean.TRUE});
                        }
                    } catch (Throwable t) {
                        log(Log.WARN, LOG_TAG, "usb dialog hook error", t);
                    }
                }
                return chain.proceed();
            });
        } catch (Throwable t) {
            log(Log.WARN, LOG_TAG, "hook UsbService.showUsbDialog failed", t);
        }
    }

    private void hookChargeViews(ClassLoader cl) {
        Class<?> infoCls = findClass(cl, "com.oplus.charge.model.OplusChargeInfo");
        if (infoCls == null) return;
        hookChargeView(cl, "com.oplus.charge.view.ChargeLevelAndLogoView", infoCls, true);
        hookChargeView(cl, "com.oplus.charge.view.FrameChargeLevelAndLogoView", infoCls, false);
    }

    private void hookChargeView(ClassLoader cl, String viewClass, Class<?> infoCls, boolean isWaterWaveView) {
        Class<?> vCls = findClass(cl, viewClass);
        if (vCls == null) return;
        Method m = findMethod(vCls, "updateChargeAnim", infoCls);
        if (m == null) return;
        try {
            hook(m).intercept(chain -> {
                Object self = chain.getThisObject();
                Object info = chain.getArg(0);

                if (isChargeWattageEnabled()) {
                    try {
                        Context ctx = (Context) callMethod(self, "getContext");
                        if (ctx != null && info != null) {
                            ChargeData cd = computeWiredChargeData(ctx);
                            if (cd.watt > 0) {
                                String curW = (String) callMethod(info, "getChargeWattage");
                                if (parseIntSafe(curW, -1) <= 0) {
                                    callMethodWithTypes(info, "setChargeWattage", new Class<?>[]{String.class}, String.valueOf(cd.watt));
                                    callMethodWithTypes(info, "setChargeWattageOrigin", new Class<?>[]{int.class}, cd.watt);
                                    callMethodWithTypes(info, "setChargerTechnology", new Class<?>[]{int.class}, computeTech(cd.watt));
                                }
                            }
                        }
                    } catch (Throwable t) {
                        log(Log.WARN, LOG_TAG, "charge before error", t);
                    }
                }

                Object ret = chain.proceed();

                try {
                    Context ctx = (Context) callMethod(self, "getContext");
                    if (ctx == null) return ret;
                    boolean enabled = isChargeWattageEnabled();
                    float density = ctx.getResources().getDisplayMetrics().density;

                    if (!enabled) {
                        hideInjectedTechView(self);
                        return ret;
                    }

                    ChargeData cd = computeWiredChargeData(ctx);
                    int sizeMode = getChargeSizeMode();
                    float wattSp = (sizeMode == 0) ? 13.0f : (sizeMode == 2 ? 18.0f : 15.5f);
                    float techSp = (sizeMode == 0) ? 13.0f : (sizeMode == 2 ? 17.0f : 15.0f);
                    float minWdp = (sizeMode == 0) ? 58f : (sizeMode == 2 ? 78f : 68f);
                    float minHdp = (sizeMode == 0) ? 20f : (sizeMode == 2 ? 26f : 23f);

                    Object tvObj = getObjectField(self, "chargeWattage");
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
                        updateActualProtocolView(self, ctx, cd, density, techSp);
                    }
                } catch (Throwable t) {
                    log(Log.WARN, LOG_TAG, "charge after error", t);
                }

                return ret;
            });
        } catch (Throwable t) {
            log(Log.WARN, LOG_TAG, "hook failed for " + viewClass, t);
        }
    }

    private static Class<?> findClass(ClassLoader cl, String name) {
        try {
            return Class.forName(name, false, cl);
        } catch (Throwable t) {
            return null;
        }
    }

    private static Method findMethod(Class<?> cls, String name, Class<?>... params) {
        Class<?> c = cls;
        while (c != null) {
            try {
                Method m = c.getDeclaredMethod(name, params);
                m.setAccessible(true);
                return m;
            } catch (NoSuchMethodException e) {
                c = c.getSuperclass();
            } catch (Throwable t) {
                return null;
            }
        }
        return null;
    }

    private static Field findField(Class<?> cls, String name) {
        Class<?> c = cls;
        while (c != null) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException e) {
                c = c.getSuperclass();
            } catch (Throwable t) {
                return null;
            }
        }
        return null;
    }

    private static Object getObjectField(Object obj, String name) {
        if (obj == null) return null;
        try {
            Field f = findField(obj.getClass(), name);
            return f != null ? f.get(obj) : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static boolean getBooleanField(Object obj, String name) {
        if (obj == null) return false;
        try {
            Field f = findField(obj.getClass(), name);
            return f != null && f.getBoolean(obj);
        } catch (Throwable t) {
            return false;
        }
    }

    private static Object callMethod(Object obj, String name) {
        if (obj == null) return null;
        try {
            Method m = findMethod(obj.getClass(), name);
            return m != null ? m.invoke(obj) : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static Object callMethodWithTypes(Object obj, String name, Class<?>[] types, Object... args) {
        if (obj == null) return null;
        try {
            Method m = findMethod(obj.getClass(), name, types);
            return m != null ? m.invoke(obj, args) : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static void hideInjectedTechView(Object viewObj) {
        try {
            Object techLayObj = getObjectField(viewObj, "techWattageLayout");
            if (techLayObj instanceof LinearLayout) {
                View existing = ((LinearLayout) techLayObj).findViewWithTag(TECH_TV_TAG);
                if (existing != null) existing.setVisibility(View.GONE);
            }
        } catch (Throwable ignored) {}
    }

    private static void updateActualProtocolView(Object viewObj, Context ctx, ChargeData cd, float density, float techSp) {
        for (String field : new String[]{"iconTechWattageLayout", "iconTechWattageSubLayout"}) {
            try {
                Object lay = getObjectField(viewObj, field);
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
            Object logoObj = getObjectField(viewObj, "chargeTechLogo");
            if (logoObj instanceof ImageView) ((ImageView) logoObj).setVisibility(View.GONE);
        } catch (Throwable ignored) {}

        Object techLayObj = getObjectField(viewObj, "techWattageLayout");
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
    private final java.util.concurrent.atomic.AtomicInteger miniFixLogs = new java.util.concurrent.atomic.AtomicInteger();

    private Object miniCall(Object target,String name,Object... args) {
        if(target==null)return null;
        for(Class<?> c=target.getClass();c!=null;c=c.getSuperclass())
            for(Method m:c.getDeclaredMethods()) {
                if(!name.equals(m.getName())||m.getParameterCount()!=args.length)continue;
                try{m.setAccessible(true);return m.invoke(target,args);}catch(Throwable ignored){}
            }
        return null;
    }

    private boolean miniFixEnabled() {
        try {SharedPreferences p=prefs();return p==null||p.getBoolean(MainActivity.KEY_MINI_FIX,true);}
        catch(Throwable t){return true;}
    }

    private void hookStableMiniWindowFix(ClassLoader cl) {
        try {
            Class<?> props=Class.forName("android.os.SystemProperties");
            String build=(String)props.getMethod("get",String.class).invoke(null,"ro.build.display.id");
            if(build==null||!build.contains("17.0.0.102")) {
                log(Log.INFO,LOG_TAG,"Mini-window guard skipped for unsupported build "+build);return;
            }
            Class<?> transitions=Class.forName("com.android.wm.shell.transition.Transitions",false,cl);
            Class<?> utils=Class.forName("com.android.wm.shell.flexibletask.FlexibleTaskTransitionUtils",false,cl);
            Method bundleMethod=null;
            for(Method m:utils.getDeclaredMethods())if(m.getName().equals("getFlexibleTaskBundleFromChange")){bundleMethod=m;break;}
            if(bundleMethod==null)throw new NoSuchMethodException("getFlexibleTaskBundleFromChange");
            bundleMethod.setAccessible(true);
            final Method getBundle=bundleMethod;
            for(Method m:transitions.getDeclaredMethods()) {
                if(!m.getName().equals("setupStartState")||m.getParameterCount()!=4)continue;
                hook(m).intercept(chain->{
                    if(miniFixEnabled())excludeUnchangedMiniWindow(chain.getArg(0),chain.getArg(1),getBundle);
                    return chain.proceed();
                });
                log(Log.INFO,LOG_TAG,"Installed stable mini-window transition guard for 102");return;
            }
            throw new NoSuchMethodException("Transitions.setupStartState");
        }catch(Throwable t){log(Log.WARN,LOG_TAG,"Mini-window guard unavailable",t);}
    }

    private void excludeUnchangedMiniWindow(Object info,Object startTransaction,Method getBundle) {
        try {
            Object tv=miniCall(info,"getType");if(!(tv instanceof Number))return;
            int type=((Number)tv).intValue();
            if(type!=1&&type!=2&&type!=3&&type!=4&&type!=1021)return;
            Object raw=miniCall(info,"getChanges");if(!(raw instanceof java.util.List))return;
            java.util.List<?> changes=(java.util.List<?>)raw;
            if(changes.size()<2)return;
            java.util.List<Object> excluded=new java.util.ArrayList<>();
            for(Object change:changes) {
                Object mv=miniCall(change,"getMode"), flags=miniCall(change,"getFlags");
                if(!(mv instanceof Number)||((Number)mv).intValue()!=6)continue;
                if(!(flags instanceof Number)||((Number)flags).intValue()!=0)continue;
                Object start=miniCall(change,"getStartAbsBounds"), end=miniCall(change,"getEndAbsBounds");
                if(start==null||!start.equals(end))continue;
                if(!java.util.Objects.equals(miniCall(change,"getStartRotation"),miniCall(change,"getEndRotation")))continue;
                if(!java.util.Objects.equals(miniCall(change,"getStartDisplayId"),miniCall(change,"getEndDisplayId")))continue;
                Object bundle=getBundle.invoke(null,change);if(bundle==null)continue;
                Object scenario=miniCall(bundle,"getInt","flexible_task_scenario");
                Object scale=miniCall(bundle,"getFloat","flexible_task_scale");
                Object miniScale=miniCall(bundle,"getFloat","key_flexible_mini_task_scale");
                Object ownAnim=miniCall(bundle,"getBoolean","flexible_task_animation");
                Object isNew=miniCall(bundle,"getBoolean","key_new_flexible_task");
                if(!(scenario instanceof Number)||((Number)scenario).intValue()!=1)continue;
                if(!Boolean.TRUE.equals(isNew)||Boolean.TRUE.equals(ownAnim))continue;
                if(!(scale instanceof Number)||!(miniScale instanceof Number))continue;
                float s=((Number)scale).floatValue(),ms=((Number)miniScale).floatValue();
                if(!(s>0f&&s<0.5f)||Math.abs(s-ms)>0.001f)continue;
                if(miniCall(change,"getTaskInfo")==null)continue;
                Object leash=miniCall(change,"getLeash");
                Object offset=miniCall(change,"getEndRelOffset");
                Object ox=getObjectField(offset,"x"),oy=getObjectField(offset,"y");
                if(leash==null||!(ox instanceof Number)||!(oy instanceof Number))continue;
                if(miniCall(startTransaction,"setMatrix",leash,s,0f,0f,s)==null)continue;
                if(miniCall(startTransaction,"setPosition",leash,((Number)ox).floatValue(),((Number)oy).floatValue())==null)continue;
                Object task=miniCall(change,"getTaskInfo");
                Object config=getObjectField(task,"configuration");
                Object windowConfig=getObjectField(config,"windowConfiguration");
                Object logicalBounds=miniCall(windowConfig,"getBounds");
                Object bw=miniCall(logicalBounds,"width"),bh=miniCall(logicalBounds,"height");
                if(bw instanceof Number&&bh instanceof Number&&((Number)bw).intValue()>0&&((Number)bh).intValue()>0)
                    miniCall(startTransaction,"setWindowCrop",leash,((Number)bw).intValue(),((Number)bh).intValue());
                excluded.add(change);
            }
            if(excluded.isEmpty()||excluded.size()==changes.size())return;
            // The unchanged overlay remains in its existing hierarchy. Do not offer it
            // as a fullscreen remote-animation target for an unrelated transition.
            changes.removeAll(excluded);
            if(miniFixLogs.incrementAndGet()<=100)
                android.util.Log.i("AvrFlexFix","Preserved transform and excluded "+excluded.size()+" unchanged mini-window target(s), transition="+type+" changes="+excluded);
        }catch(Throwable t){
            if(miniFixLogs.incrementAndGet()<=5)log(Log.WARN,LOG_TAG,"Mini-window transition check failed",t);
        }
    }

    private boolean isPanoramicAodEnabled() {
        try {
            SharedPreferences p = prefs();
            return p == null || p.getBoolean(MainActivity.KEY_PANORAMIC_AOD, true);
        } catch (Throwable t) {
            return true;
        }
    }

    private void hookPanoramicAod(ClassLoader cl) {
        try {
            Class<?> stc = findClass(cl, "com.oplus.systemui.aod.display.SmoothTransitionController");
            if (stc == null) return;
            Method getFeat = findMethod(stc, "getDisplayPanelFeature", int.class, int[].class);
            if (getFeat != null) {
                hook(getFeat).intercept(chain -> {
                    Object res = chain.proceed();
                    try {
                        if (!isPanoramicAodEnabled()) return res;
                        Object arg0 = chain.getArg(0);
                        if (arg0 instanceof Integer && ((Integer) arg0).intValue() == 217) {
                            boolean hasReal = (res instanceof int[]) && ((int[]) res).length > 0 && ((int[]) res)[0] > 0;
                            if (!hasReal) {
                                Object arg1 = chain.getArg(1);
                                int[] out = (arg1 instanceof int[] && ((int[]) arg1).length > 0) ? (int[]) arg1 : new int[1];
                                out[0] = 0x0E; // bit1=SmoothTransition | bit2=Panoramic | bit3=PanoramicAllDay (bit0=0 -> gotoDozeWithOff=true)
                                android.util.Log.i("AvrPanoramicAod", "Spoofed displayPanelFeature(217) -> [14]");
                                return out;
                            }
                        }
                    } catch (Throwable t) {
                        log(Log.WARN, LOG_TAG, "hookPanoramicAod intercept error", t);
                    }
                    return res;
                });
            }
            // When user disables the switch and restarts SystemUI, bypass OOS's "already ON, skip" guard
            // so oplus_keyguard_panoramic_aod_support & all_day_support cleanly reset back to 0.
            Method setSupport = findMethod(stc, "setPanoramicStatusForApplication", boolean.class);
            if (setSupport != null) {
                final Class<?> proxyCls = findClass(cl, "com.oplusos.systemui.common.settingsvalue.AbsSettingsValueProxy");
                final Method setSecure = proxyCls != null
                        ? findMethod(proxyCls, "setSecureIntValueWithResult", Context.class, String.class, int.class)
                        : null;
                hook(setSupport).intercept(chain -> {
                    try {
                        if (!isPanoramicAodEnabled() && Boolean.FALSE.equals(chain.getArg(0)) && setSecure != null) {
                            Object ctx = getObjectField(chain.getThisObject(), "mContext");
                            if (ctx instanceof Context) {
                                setSecure.invoke(null, ctx, "oplus_keyguard_panoramic_aod_support", 0);
                                setSecure.invoke(null, ctx, "oplus_keyguard_panoramic_aod_all_day_support", 0);
                                android.util.Log.i("AvrPanoramicAod", "Reset panoramic AOD support flags to 0 (switch disabled)");
                                return null;
                            }
                        }
                    } catch (Throwable t) {
                        log(Log.WARN, LOG_TAG, "panoramic AOD reset hook error", t);
                    }
                    return chain.proceed();
                });
            }
            log(Log.INFO, LOG_TAG, "Installed Panoramic AOD hook");
        } catch (Throwable t) {
            log(Log.WARN, LOG_TAG, "hookPanoramicAod failed", t);
        }
    }

}
