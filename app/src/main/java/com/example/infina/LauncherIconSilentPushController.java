package com.example.infina;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ProcessLifecycleOwner;

import java.util.Map;

/**
 * Bridge between silent FCM pushes and {@link LauncherIconApplier}.
 *
 * Responsibilities:
 *   1. Accept a silent push carrying a {@link #PAYLOAD_VARIANT} key.
 *   2. Decide *when* to actually swap the launcher alias:
 *        - Background -> apply immediately.
 *        - Foreground -> defer until the next time the process backgrounds.
 *      Some OEM launchers briefly drop the app drawer entry when an alias is
 *      toggled while the app is visible, so we wait until the user has left.
 *   3. Survive process death: the requested variant is persisted to
 *      SharedPreferences and re-hydrated on {@link #init(Context)}. This covers
 *      the case where a push arrived while the app was foregrounded and the
 *      OS killed the process before the user backgrounded it; without
 *      persistence the deferred swap would be lost.
 *
 * Usage: call {@link #init(Context)} exactly once from {@code Application.onCreate}
 * and route silent pushes here from the FCM service.
 */
public final class LauncherIconSilentPushController {

    private static final String TAG = "INFINA_ICON";

    // Persistence -- so a variant requested while the process was dead is not lost.
    private static final String PREFS_NAME = "infina_icon_state";
    private static final String KEY_PENDING = "pending_variant";

    // FCM payload keys we read.
    public static final String PAYLOAD_SILENT = "silent";
    public static final String PAYLOAD_VARIANT = "logo";

    // ---------------------------------------------------------------------
    // Singleton
    // ---------------------------------------------------------------------

    private static LauncherIconSilentPushController instance;

    public static synchronized LauncherIconSilentPushController getInstance() {
        if (instance == null) {
            instance = new LauncherIconSilentPushController();
        }
        return instance;
    }

    private LauncherIconSilentPushController() { }

    // ---------------------------------------------------------------------
    // State
    // ---------------------------------------------------------------------

    private Context appContext;
    private boolean initialized;

    /** Variant that was requested but has not yet been applied. Null when nothing is pending. */
    private volatile String pendingVariant;

    /** Tracked via ProcessLifecycleOwner. Drives the background-vs-foreground decision. */
    private volatile boolean isForeground;

    // ---------------------------------------------------------------------
    // Initialization
    // ---------------------------------------------------------------------

    /**
     * Wires up ProcessLifecycleOwner and re-hydrates any variant persisted by
     * a previous process (a silent push may have arrived while the app was
     * killed and not yet been applied).
     *
     * Safe to call multiple times; subsequent calls are no-ops.
     */
    public synchronized void init(@NonNull Context context) {
        if (initialized) return;
        appContext = context.getApplicationContext();
        initialized = true;

        rehydratePendingVariant();
        observeProcessLifecycleOnMainThread();

        // Cold-start case: if we re-hydrated a pending variant and the process
        // started up in the background, onStop won't fire to drain it -- so do it now.
        if (!TextUtils.isEmpty(pendingVariant) && !isForeground) {
            applyPendingVariant();
        }

        Log.d(TAG, "controller initialized; rehydrated pending=" + pendingVariant);
    }

    /** Pulls the last persisted variant (if any) back into memory. */
    private void rehydratePendingVariant() {
        String persisted = prefs().getString(KEY_PENDING, null);
        if (!TextUtils.isEmpty(persisted)) {
            pendingVariant = persisted;
        }
    }

    /**
     * Registers the lifecycle observer that flips {@link #isForeground} and
     * drains pending variants on background.
     *
     * ProcessLifecycleOwner must be touched on the main thread, so we hop over
     * if we are not already on it.
     */
    private void observeProcessLifecycleOnMainThread() {
        Runnable register = () -> ProcessLifecycleOwner.get().getLifecycle().addObserver(
                new DefaultLifecycleObserver() {
                    @Override
                    public void onStart(@NonNull LifecycleOwner owner) {
                        isForeground = true;
                    }

                    @Override
                    public void onStop(@NonNull LifecycleOwner owner) {
                        isForeground = false;
                        // Process just went to background -- safe to swap the alias now.
                        applyPendingVariant();
                    }
                });

        if (Looper.myLooper() == Looper.getMainLooper()) {
            register.run();
        } else {
            new Handler(Looper.getMainLooper()).post(register);
        }
    }

    // ---------------------------------------------------------------------
    // FCM entry point
    // ---------------------------------------------------------------------

    /**
     * Called by the FCM service when a silent push with the icon-change payload
     * is received. Records the requested variant, persists it, and applies
     * immediately iff the process is already backgrounded. If the process is
     * foregrounded the apply is deferred to the next {@code onStop}.
     */
    public void onSilentPushReceived(Map<String, String> data) {
        if (!initialized) {
            Log.w(TAG, "onSilentPushReceived before init() -- ignoring");
            return;
        }
        if (data == null) return;

        String raw = data.get(PAYLOAD_VARIANT);
        String variant = LauncherIconApplier.normalize(raw);

        // Stage the request -- in memory and on disk -- before doing anything else,
        // so a process kill cannot lose it.
        pendingVariant = variant;
        persist(variant);

        Log.d(TAG, "silent push received: raw=" + raw
                + " normalized=" + variant
                + " isForeground=" + isForeground);

        if (!isForeground) {
            applyPendingVariant();
        }
        // If foreground, the swap waits for onStop to fire -- see observeProcessLifecycleOnMainThread.
    }

    // ---------------------------------------------------------------------
    // Apply pipeline
    // ---------------------------------------------------------------------

    /**
     * Drains the pending variant through {@link LauncherIconApplier}. Clears
     * persisted state on success; on failure, leaves it intact so the next
     * trigger (push or onStop) can retry.
     *
     * Safe to call when there is nothing pending.
     */
    public synchronized void applyPendingVariant() {
        if (!initialized || appContext == null) return;

        String variant = pendingVariant;
        if (TextUtils.isEmpty(variant)) return;

        try {
            LauncherIconApplier.apply(appContext, variant);
            pendingVariant = null;
            clearPersisted();
            Log.d(TAG, "applied pending variant=" + variant);
        } catch (Throwable t) {
            // Leave pendingVariant + persisted state intact so the next trigger retries.
            Log.e(TAG, "applyPendingVariant failed; will retry on next trigger", t);
        }
    }

    // ---------------------------------------------------------------------
    // Persistence helpers
    // ---------------------------------------------------------------------

    private SharedPreferences prefs() {
        return appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    private void persist(String variant) {
        prefs().edit().putString(KEY_PENDING, variant).apply();
    }

    private void clearPersisted() {
        prefs().edit().remove(KEY_PENDING).apply();
    }
}
