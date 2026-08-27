package com.example.infina;

import android.Manifest;
import android.app.ActivityManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.SimpleTarget;
import com.bumptech.glide.request.transition.Transition;
import com.clevertap.android.sdk.pushnotification.fcm.CTFcmMessageHandler;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

/**
 * Firebase Cloud Messaging entry point.
 *
 * Every incoming push is classified into one of three buckets and routed
 * accordingly:
 *
 *   1. Silent icon-change push -> forwarded to {@link LauncherIconSilentPushController}
 *                                 so the launcher alias can be swapped. No UI is shown.
 *   2. Big-picture push        -> rendered locally via {@link #showLargeImageNotification}
 *                                 so we can attach a remote image with Glide.
 *   3. Everything else         -> delegated to CleverTap's default handler.
 *
 * Classification is driven purely by keys in the FCM data payload:
 *   - "silent"      == "true"  -> bucket 1
 *   - "big_picture" == "true"  -> bucket 2
 *   - otherwise                -> bucket 3
 */
public class MyFcmMessageListenerService extends FirebaseMessagingService {

    private static final String TAG = "MYFCMLIST";

    // Notification channel used by the locally-rendered big-picture style.
    private static final String CHANNEL_ID = "big_picture_channel";
    private static final String CHANNEL_NAME = "Big Picture Notifications";
    private static final String CHANNEL_DESCRIPTION = "Large image notifications";

    // Payload keys we read off the FCM data map.
    private static final String KEY_SILENT = "silent";
    private static final String KEY_BIG_PICTURE = "big_picture";
    private static final String KEY_TITLE = "nt";
    private static final String KEY_MESSAGE = "nm";
    private static final String KEY_IMAGE_URL = "wzrk_bp";
    private static final String KEY_LOGO = "logo";

    // Launcher icon variants accepted in the "logo" payload value.
    private static final String VARIANT_DEFAULT = "default";
    private static final String VARIANT_HALLOWEEN = "halloween";
    private static final String VARIANT_DIWALI = "diwali";
    private static final String VARIANT_CHRISTMAS = "christmas";

    // Activity-alias suffixes (joined with packageName at runtime).
    private static final String ALIAS_DEFAULT = ".IconAliasDefault";
    private static final String ALIAS_HALLOWEEN = ".IconAliasHalloween";
    private static final String ALIAS_DIWALI = ".IconAliasDiwali";
    private static final String ALIAS_CHRISTMAS = ".IconAliasChristmas";

    // ---------------------------------------------------------------------
    // FCM entry point
    // ---------------------------------------------------------------------

    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        try {
            Map<String, String> data = message.getData();
            if (data.isEmpty()) return;

            // Bucket 1 -- silent push that changes the launcher icon variant.
            // Apply alias directly here (test approach): check current vs requested,
            // skip if already on target to avoid an unnecessary toggle that would
            // clear the task from recents.
            if (isFlagTrue(data.get(KEY_SILENT))) {
                handleSilentIconChange(data);
                return;
            }

            // Bucket 2 -- push that carries a remote big-picture image we render ourselves.
            if (isFlagTrue(data.get(KEY_BIG_PICTURE))) {
                showLargeImageNotification(toBundle(data));
                return;
            }

            // Bucket 3 -- anything else, let CleverTap render it normally.
            new CTFcmMessageHandler().createNotification(getApplicationContext(), message);

        } catch (Throwable t) {
            Log.e(TAG, "Error handling FCM message", t);
        }
    }

    // ---------------------------------------------------------------------
    // Routing helpers
    // ---------------------------------------------------------------------

    /** Treats null and non-"true" values as false; case-insensitive. */
    private static boolean isFlagTrue(@Nullable String value) {
        return "true".equalsIgnoreCase(value);
    }

    /**
     * Read the "logo" value from the payload, check if the target alias is
     * already enabled, and toggle the aliases inline if not. Mirrors the
     * inline-in-FCM pattern: no SharedPreferences, no cold-start reconcile.
     *
     * Skips the toggle entirely if the app has any active task (foreground or
     * backgrounded-in-recents) -- toggling the active launcher alias would
     * clear that task from recents, which we want to avoid.
     */
    private void handleSilentIconChange(Map<String, String> data) {
        String logo = data.get(KEY_LOGO);
        if (logo == null) return;

        if (hasActiveAppTask()) {
            Log.d(TAG, "App is in foreground/background. Skipping icon change for: " + logo);
            return;
        }

        String variant = logo.trim().toLowerCase();

        switch (variant) {
            case VARIANT_HALLOWEEN: {
                ComponentName target = new ComponentName(
                        getPackageName(), getPackageName() + ALIAS_HALLOWEEN);
                if (!isEnabled(target)) {
                    Log.d(TAG, "Halloween state change detected. Applying icon...");
                    enableHalloweenIcon();
                }
                break;
            }
            case VARIANT_DIWALI: {
                ComponentName target = new ComponentName(
                        getPackageName(), getPackageName() + ALIAS_DIWALI);
                if (!isEnabled(target)) {
                    Log.d(TAG, "Diwali state change detected. Applying icon...");
                    enableDiwaliIcon();
                }
                break;
            }
            case VARIANT_CHRISTMAS: {
                ComponentName target = new ComponentName(
                        getPackageName(), getPackageName() + ALIAS_CHRISTMAS);
                if (!isEnabled(target)) {
                    Log.d(TAG, "Christmas state change detected. Applying icon...");
                    enableChristmasIcon();
                }
                break;
            }
            case VARIANT_DEFAULT: {
                ComponentName target = new ComponentName(
                        getPackageName(), getPackageName() + ALIAS_DEFAULT);
                if (!isEnabled(target)) {
                    Log.d(TAG, "Default state change detected. Applying icon...");
                    enableDefaultIcon();
                }
                break;
            }
            default:
                Log.d(TAG, "Unknown logo variant: " + logo);
        }
    }

    private boolean isEnabled(ComponentName component) {
        return getPackageManager().getComponentEnabledSetting(component)
                == PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
    }

    /**
     * True when the app has any task (foreground or backgrounded-in-recents).
     * Used to avoid toggling the active launcher alias while a user-visible
     * task exists -- toggling would clear that task from recents.
     */
    private boolean hasActiveAppTask() {
        ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        if (am == null) return false;
        return !am.getAppTasks().isEmpty();
    }

    private void enableDefaultIcon() {
        PackageManager pm = getPackageManager();
        String pkg = getPackageName();
        ComponentName defAlias = new ComponentName(pkg, pkg + ALIAS_DEFAULT);
        ComponentName hAlias = new ComponentName(pkg, pkg + ALIAS_HALLOWEEN);
        ComponentName dAlias = new ComponentName(pkg, pkg + ALIAS_DIWALI);
        ComponentName cAlias = new ComponentName(pkg, pkg + ALIAS_CHRISTMAS);

        pm.setComponentEnabledSetting(defAlias, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
        pm.setComponentEnabledSetting(hAlias, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
        pm.setComponentEnabledSetting(dAlias, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
        pm.setComponentEnabledSetting(cAlias, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
    }

    private void enableHalloweenIcon() {
        PackageManager pm = getPackageManager();
        String pkg = getPackageName();
        ComponentName defAlias = new ComponentName(pkg, pkg + ALIAS_DEFAULT);
        ComponentName hAlias = new ComponentName(pkg, pkg + ALIAS_HALLOWEEN);
        ComponentName dAlias = new ComponentName(pkg, pkg + ALIAS_DIWALI);
        ComponentName cAlias = new ComponentName(pkg, pkg + ALIAS_CHRISTMAS);

        pm.setComponentEnabledSetting(hAlias, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
        pm.setComponentEnabledSetting(defAlias, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
        pm.setComponentEnabledSetting(dAlias, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
        pm.setComponentEnabledSetting(cAlias, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
    }

    private void enableDiwaliIcon() {
        PackageManager pm = getPackageManager();
        String pkg = getPackageName();
        ComponentName defAlias = new ComponentName(pkg, pkg + ALIAS_DEFAULT);
        ComponentName hAlias = new ComponentName(pkg, pkg + ALIAS_HALLOWEEN);
        ComponentName dAlias = new ComponentName(pkg, pkg + ALIAS_DIWALI);
        ComponentName cAlias = new ComponentName(pkg, pkg + ALIAS_CHRISTMAS);

        pm.setComponentEnabledSetting(dAlias, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
        pm.setComponentEnabledSetting(defAlias, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
        pm.setComponentEnabledSetting(hAlias, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
        pm.setComponentEnabledSetting(cAlias, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
    }

    private void enableChristmasIcon() {
        PackageManager pm = getPackageManager();
        String pkg = getPackageName();
        ComponentName defAlias = new ComponentName(pkg, pkg + ALIAS_DEFAULT);
        ComponentName hAlias = new ComponentName(pkg, pkg + ALIAS_HALLOWEEN);
        ComponentName dAlias = new ComponentName(pkg, pkg + ALIAS_DIWALI);
        ComponentName cAlias = new ComponentName(pkg, pkg + ALIAS_CHRISTMAS);

        pm.setComponentEnabledSetting(cAlias, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
        pm.setComponentEnabledSetting(defAlias, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
        pm.setComponentEnabledSetting(hAlias, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
        pm.setComponentEnabledSetting(dAlias, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
    }

    /** Copies the FCM data map into a Bundle so it can flow through notification APIs. */
    private static Bundle toBundle(Map<String, String> data) {
        Bundle bundle = new Bundle();
        for (Map.Entry<String, String> entry : data.entrySet()) {
            bundle.putString(entry.getKey(), entry.getValue());
        }
        return bundle;
    }

    // ---------------------------------------------------------------------
    // Big-picture notification rendering
    // ---------------------------------------------------------------------

    /**
     * Builds and shows a BigPictureStyle notification.
     *
     * Title, body, and image URL come from the FCM data payload. The image is
     * fetched off the main thread via Glide; if it fails -- or no URL is given --
     * the notification is posted as a plain BigTextStyle instead.
     */
    private void showLargeImageNotification(Bundle extras) {
        String title = extras.getString(KEY_TITLE, "");
        String message = extras.getString(KEY_MESSAGE, "");
        String imageUrl = extras.getString(KEY_IMAGE_URL);

        int notificationId = (int) System.currentTimeMillis();

        createNotificationChannel();

        NotificationCompat.Builder builder = buildBaseNotification(title, message, notificationId);

        if (imageUrl == null || imageUrl.isEmpty()) {
            postNotification(notificationId, builder);
            return;
        }

        loadImageAndPost(imageUrl, notificationId, builder);
    }

    /** Notification skeleton common to both the text-only and big-picture paths. */
    private NotificationCompat.Builder buildBaseNotification(String title,
                                                             String message,
                                                             int notificationId) {
        Intent launchIntent = new Intent(this, MainActivity.class);
        launchIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent contentIntent = PendingIntent.getActivity(
                this,
                notificationId,
                launchIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
        );

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setContentIntent(contentIntent)
                .setDefaults(NotificationCompat.DEFAULT_ALL);
    }

    /** Loads the remote image with Glide; upgrades to BigPictureStyle on success, falls back on failure. */
    private void loadImageAndPost(String imageUrl,
                                  int notificationId,
                                  NotificationCompat.Builder builder) {
        Glide.with(this)
                .asBitmap()
                .load(imageUrl)
                .into(new SimpleTarget<Bitmap>() {
                    @Override
                    public void onResourceReady(@NonNull Bitmap bitmap,
                                                @Nullable Transition<? super Bitmap> transition) {
                        NotificationCompat.BigPictureStyle style =
                                new NotificationCompat.BigPictureStyle()
                                        .bigPicture(bitmap)
                                        .bigLargeIcon((Bitmap) null);

                        builder.setStyle(style)
                               .setLargeIcon(bitmap);

                        postNotification(notificationId, builder);
                    }

                    @Override
                    public void onLoadFailed(@Nullable Drawable errorDrawable) {
                        // Glide failed -- fall back to the plain BigTextStyle skeleton.
                        postNotification(notificationId, builder);
                    }
                });
    }

    /**
     * Posts the notification, respecting Android 13's runtime POST_NOTIFICATIONS
     * permission. If the permission has not been granted the notification is
     * silently dropped, since the system would deny it anyway.
     */
    private void postNotification(int notificationId, NotificationCompat.Builder builder) {
        boolean hasPermission = ActivityCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED;

        if (!hasPermission) return;

        NotificationManagerCompat.from(this).notify(notificationId, builder.build());
    }

    // ---------------------------------------------------------------------
    // Notification channel
    // ---------------------------------------------------------------------

    /**
     * Creates the big-picture notification channel on Android 8.0+.
     * Calling this on every push is safe -- the system collapses duplicates.
     */
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;

        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
        );
        channel.setDescription(CHANNEL_DESCRIPTION);
        channel.enableLights(true);
        channel.enableVibration(true);

        getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }
}
