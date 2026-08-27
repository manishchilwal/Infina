package com.example.infina;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.NonNull;

import java.util.Map;

/**
 * Silent push controller.
 *
 * New architecture:
 * - Silent push ONLY stores the desired launcher variant.
 * - No launcher alias switching happens here anymore.
 * - Alias switching is performed ONLY during cold app start.
 */
public final class LauncherIconSilentPushController {

    private static final String TAG = "INFINA_ICON";

    private static final String PREFS_NAME = "infina_icon_state";

    public static final String KEY_DESIRED_VARIANT = "desired_variant";

    public static final String PAYLOAD_VARIANT = "logo";

    private static LauncherIconSilentPushController instance;

    public static synchronized LauncherIconSilentPushController getInstance() {

        if (instance == null) {
            instance = new LauncherIconSilentPushController();
        }

        return instance;
    }

    private Context appContext;

    private LauncherIconSilentPushController() {
    }

    public void init(@NonNull Context context) {

        appContext = context.getApplicationContext();

        Log.d(TAG, "LauncherIconSilentPushController initialized");
    }

    /**
     * Silent push now ONLY stores desired variant.
     */
    public void onSilentPushReceived(Map<String, String> data) {

        if (data == null || appContext == null) {
            return;
        }

        String raw = data.get(PAYLOAD_VARIANT);

        String normalized =
                LauncherIconApplier.normalize(raw);

        persistDesiredVariant(normalized);

        Log.d(
                TAG,
                "Silent push received. Stored desired variant = "
                        + normalized
        );
    }

    public String getDesiredVariant() {

        String stored =
                prefs().getString(
                        KEY_DESIRED_VARIANT,
                        LauncherIconApplier.DEFAULT_VARIANT
                );

        return LauncherIconApplier.normalize(stored);
    }

    private void persistDesiredVariant(String variant) {

        boolean success =
                prefs()
                        .edit()
                        .putString(KEY_DESIRED_VARIANT, variant)
                        .commit();

        Log.d(
                TAG,
                "Desired variant persisted = "
                        + variant
                        + ", success = "
                        + success
        );
    }

    private SharedPreferences prefs() {

        return appContext.getSharedPreferences(
                PREFS_NAME,
                Context.MODE_PRIVATE
        );
    }
}