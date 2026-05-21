package com.example.infina;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.text.TextUtils;
import android.util.Log;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Toggles the app's launcher icon by enabling exactly one activity-alias
 * declared in AndroidManifest.xml and disabling the rest.
 *
 * Stateless and stand-alone: no lifecycle, no Firebase, no Product Experience.
 */
public final class LauncherIconApplier {

    public static final String DEFAULT_VARIANT = "default";

    private static final String TAG = "INFINA_ICON";

    /** Variant -> alias suffix (appended to packageName at apply time). */
    private static final Map<String, String> VARIANT_ALIAS;

    static {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("default", ".IconAliasDefault");
        m.put("halloween", ".IconAliasHalloween");
        m.put("diwali", ".IconAliasDiwali");
        m.put("christmas", ".IconAliasChristmas");
        VARIANT_ALIAS = Collections.unmodifiableMap(m);
    }

    private LauncherIconApplier() {
        // utility class; not instantiable
    }

    /**
     * @return the canonical lowercase variant name if supported, otherwise {@link #DEFAULT_VARIANT}
     */
    public static String normalize(String raw) {
        if (TextUtils.isEmpty(raw)) return DEFAULT_VARIANT;
        String key = raw.trim().toLowerCase(Locale.ROOT);
        return VARIANT_ALIAS.containsKey(key) ? key : DEFAULT_VARIANT;
    }

    /**
     * Enables the alias for {@code variant} and disables all others.
     * Enable-first, disable-after ordering keeps the launcher entry present
     * across the transition. Idempotent: no PackageManager writes are issued
     * when the desired alias is already enabled and the others already disabled.
     *
     * @param context any Context — the application context is used internally
     * @param variant one of: default, halloween, diwali, christmas (others fall back to default)
     */
    public static synchronized void apply(Context context, String variant) {
        if (context == null) {
            Log.w(TAG, "apply() called with null context — skipping");
            return;
        }

        Context appContext = context.getApplicationContext();
        PackageManager pm = appContext.getPackageManager();
        String pkg = appContext.getPackageName();
        String target = normalize(variant);

        String targetAliasSuffix = VARIANT_ALIAS.get(target);
        ComponentName targetComponent = new ComponentName(pkg, pkg + targetAliasSuffix);

        // Idempotency: bail out if nothing needs changing.
        if (isAlreadyApplied(pm, pkg, target)) {
            Log.d(TAG, "apply(" + target + "): already in desired state, no-op");
            return;
        }

        // 1. Enable target FIRST so the launcher entry never vanishes mid-transition.
        setEnabled(pm, targetComponent, true);

        // 2. Disable the rest AFTERWARD.
        for (Map.Entry<String, String> entry : VARIANT_ALIAS.entrySet()) {
            if (entry.getKey().equals(target)) continue;
            ComponentName other = new ComponentName(pkg, pkg + entry.getValue());
            setEnabled(pm, other, false);
        }

        Log.d(TAG, "apply(" + target + "): launcher alias updated");
    }

    private static boolean isAlreadyApplied(PackageManager pm, String pkg, String targetVariant) {
        for (Map.Entry<String, String> entry : VARIANT_ALIAS.entrySet()) {
            ComponentName cn = new ComponentName(pkg, pkg + entry.getValue());
            int state = pm.getComponentEnabledSetting(cn);
            boolean enabled = (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED);
            // DEFAULT means "use manifest default"; IconAliasDefault is manifest-enabled, others manifest-disabled.
            if (state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT) {
                enabled = entry.getKey().equals(DEFAULT_VARIANT);
            }
            boolean shouldBeEnabled = entry.getKey().equals(targetVariant);
            if (enabled != shouldBeEnabled) return false;
        }
        return true;
    }

    private static void setEnabled(PackageManager pm, ComponentName component, boolean enable) {
        int desired = enable
                ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                : PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
        try {
            pm.setComponentEnabledSetting(component, desired, PackageManager.DONT_KILL_APP);
        } catch (Throwable t) {
            Log.e(TAG, "setComponentEnabledSetting failed for " + component.flattenToShortString(), t);
        }
    }
}
