package io.github.nrca5gplus;

import android.telephony.TelephonyDisplayInfo;
import android.telephony.TelephonyManager;
import java.util.List;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class Hook implements IXposedHookLoadPackage {
    // true: on NSA, LTE anchor + 1 NR carrier also counts
    private static final boolean COUNT_LTE = false;
    private static final String TAG = "NrCa5gPlus: ";
    private String last = "";

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) {
        if (!"com.android.phone".equals(lp.packageName)) return;
        try {
            XposedHelpers.findAndHookMethod(
                    "com.android.internal.telephony.NetworkTypeController",
                    lp.classLoader, "getCurrentOverrideNetworkType", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (param.hasThrowable()) return;
                    List<?> pccs = (List<?>) XposedHelpers.getObjectField(
                            param.thisObject, "mPhysicalChannelConfigs");
                    if (pccs == null) return;
                    int nr = 0;
                    for (Object c : pccs) {
                        int type = (Integer) XposedHelpers.callMethod(c, "getNetworkType");
                        if (type == TelephonyManager.NETWORK_TYPE_NR) nr++;
                    }
                    String now = "carriers=" + pccs.size() + " nr=" + nr;
                    if (!now.equals(last)) XposedBridge.log(TAG + now);
                    last = now;
                    if (COUNT_LTE ? nr >= 1 && pccs.size() > 1 : nr > 1) {
                        param.setResult(TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_ADVANCED);
                    }
                }
            });
            XposedBridge.log(TAG + "hooked");
        } catch (Throwable t) {
            XposedBridge.log(TAG + "hook failed: " + t);
        }
    }
}
