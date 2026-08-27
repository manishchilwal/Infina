package com.example.infina;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Handles launcher alias switching.
 *
 * New architecture:
 * - Silent push only stores desired icon.
 * - Cold app start reconciles current vs desired icon.
 * - If mismatch exists:
 *      apply alias
 *      restart app process
 */
public final class LauncherIconApplier {

    public static final String DEFAULT_VARIANT = "default";

    private static final String TAG = "INFINA_ICON";

    /**
     * Variant -> alias mapping.
     */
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
    }

    /**
     * Normalizes variant name.
     */
    public static String normalize(String raw) {

        if (TextUtils.isEmpty(raw)) {
            return DEFAULT_VARIANT;
        }

        String key =
                raw.trim().toLowerCase(Locale.ROOT);

        return VARIANT_ALIAS.containsKey(key)
                ? key
                : DEFAULT_VARIANT;
    }

    /**
     * Main cold-start reconciliation method.
     */
    public static void reconcileAndApplyIfNeeded(
            Context context
    ) {

        try {

            String desiredVariant =
                    LauncherIconSilentPushController
                            .getInstance()
                            .getDesiredVariant();

            String currentVariant =
                    getCurrentActiveVariant(context);

            Log.d(
                    TAG,
                    "Current Variant = "
                            + currentVariant
                            + ", Desired Variant = "
                            + desiredVariant
            );

            if (desiredVariant.equals(currentVariant)) {

                Log.d(
                        TAG,
                        "Launcher icon already correct. No changes required."
                );

                return;
            }

            Log.d(
                    TAG,
                    "Launcher icon mismatch detected. Applying variant."
            );

            apply(context, desiredVariant);

            restartApplication(context);

        } catch (Throwable t) {

            Log.e(
                    TAG,
                    "reconcileAndApplyIfNeeded failed",
                    t
            );
        }
    }

    /**
     * Applies launcher alias.
     */
    public static synchronized void apply(
            Context context,
            String variant
    ) {

        if (context == null) {
            return;
        }

        Context appContext =
                context.getApplicationContext();

        PackageManager pm =
                appContext.getPackageManager();

        String pkg =
                appContext.getPackageName();

        String target =
                normalize(variant);

        String targetAlias =
                VARIANT_ALIAS.get(target);

        ComponentName targetComponent =
                new ComponentName(
                        pkg,
                        pkg + targetAlias
                );

        Log.d(
                TAG,
                "Applying launcher variant = " + target
        );

        /**
         * Enable target FIRST.
         */
        setEnabled(
                pm,
                targetComponent,
                true
        );

        /**
         * Disable all others AFTERWARD.
         */
        for (Map.Entry<String, String> entry :
                VARIANT_ALIAS.entrySet()) {

            if (entry.getKey().equals(target)) {
                continue;
            }

            ComponentName other =
                    new ComponentName(
                            pkg,
                            pkg + entry.getValue()
                    );

            setEnabled(
                    pm,
                    other,
                    false
            );
        }

        Log.d(
                TAG,
                "Launcher alias switch completed"
        );
    }

    /**
     * Finds currently active launcher alias.
     */
    public static String getCurrentActiveVariant(
            Context context
    ) {

        Context appContext =
                context.getApplicationContext();

        PackageManager pm =
                appContext.getPackageManager();

        String pkg =
                appContext.getPackageName();

        for (Map.Entry<String, String> entry :
                VARIANT_ALIAS.entrySet()) {

            ComponentName cn =
                    new ComponentName(
                            pkg,
                            pkg + entry.getValue()
                    );

            int state =
                    pm.getComponentEnabledSetting(cn);

            boolean enabled =
                    state ==
                            PackageManager.COMPONENT_ENABLED_STATE_ENABLED;

            /**
             * DEFAULT means:
             * use manifest state.
             */
            if (state ==
                    PackageManager.COMPONENT_ENABLED_STATE_DEFAULT) {

                enabled =
                        entry.getKey()
                                .equals(DEFAULT_VARIANT);
            }

            if (enabled) {
                return entry.getKey();
            }
        }

        return DEFAULT_VARIANT;
    }

    /**
     * Enables/disables alias.
     */
    private static void setEnabled(
            PackageManager pm,
            ComponentName component,
            boolean enable
    ) {

        int desired =
                enable
                        ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                        : PackageManager.COMPONENT_ENABLED_STATE_DISABLED;

        pm.setComponentEnabledSetting(
                component,
                desired,
                PackageManager.DONT_KILL_APP
        );

        Log.d(
                TAG,
                component.getClassName()
                        + " -> "
                        + (enable ? "ENABLED" : "DISABLED")
        );
    }

    /**
     * Relaunch app for OEM launcher consistency.
     */
    private static void restartApplication(
            Context context
    ) {

        new Handler(Looper.getMainLooper())
                .postDelayed(() -> {

                    try {

                        PackageManager pm =
                                context.getPackageManager();

                        Intent intent =
                                pm.getLaunchIntentForPackage(
                                        context.getPackageName()
                                );

                        if (intent == null) {
                            return;
                        }

                        intent.addFlags(
                                Intent.FLAG_ACTIVITY_NEW_TASK
                                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
                                        | Intent.FLAG_ACTIVITY_CLEAR_TOP
                        );

                        context.startActivity(intent);

                        /**
                         * Controlled process exit.
                         */
                        Runtime.getRuntime().exit(0);

                    } catch (Throwable t) {

                        Log.e(
                                TAG,
                                "Failed to restart app",
                                t
                        );
                    }

                }, 300);
    }
}