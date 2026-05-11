package com.example.infina;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresPermission;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.SimpleTarget;
import com.bumptech.glide.request.transition.Transition;
import com.clevertap.android.sdk.CleverTapAPI;
import com.clevertap.android.sdk.pushnotification.NotificationInfo;
import com.clevertap.android.sdk.pushnotification.fcm.CTFcmMessageHandler;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;
import java.util.Objects;

/**
 * Firebase Cloud Messaging service that intercepts incoming push notifications.
 * Routes messages to custom rendering (big picture notification) or the default
 * CleverTap notification handler based on the presence of a "big_picture" flag in the payload.
 */
public class MyFcmMessageListenerService extends FirebaseMessagingService {

    private static final String CHANNEL_ID = "big_picture_channel";

    /**
     * Called when an FCM message is received while the app is in foreground or background.
     * Converts the data payload to a Bundle and decides whether to show a custom large-image
     * notification or delegate to CleverTap's default handler.
     *
     * @param message the incoming FCM RemoteMessage
     */
    @Override
    public void onMessageReceived(RemoteMessage message) {

        try {
            if (message.getData().isEmpty()) return;

            // Convert data payload to Bundle
            Bundle extras = new Bundle();
            for (Map.Entry<String, String> entry : message.getData().entrySet()) {
                extras.putString(entry.getKey(), entry.getValue());
            }


            // Decide rendering ownership
            boolean hasBigPicture =
                    extras.containsKey("big_picture") &&
                            "true".equalsIgnoreCase(extras.getString("big_picture"));

            if (hasBigPicture) {
                largeImageNotification(extras);
            } else {
                new CTFcmMessageHandler().createNotification(getApplicationContext(), message);
            }

        } catch (Throwable t) {
            Log.e("MYFCMLIST", "Error handling FCM message", t);
        }
    }

    /**
     * Builds and displays a notification with a large image (BigPicture style).
     * Reads title, message, and image URL from the FCM data payload.
     * Uses Glide to asynchronously load the image; falls back to a text-only notification if loading fails.
     * Tapping the notification opens MainActivity.
     *
     * @param extras the FCM data payload as a Bundle
     */
    private void largeImageNotification(Bundle extras) {

        String title = extras.getString("nt", "");
        String message = extras.getString("nm", "");
        String imageUrl = extras.getString("wzrk_bp");

        int notificationId = (int) System.currentTimeMillis();

        createNotificationChannel();

        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                notificationId,
                intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
        );

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(this, CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_launcher_foreground)
                        .setContentTitle(title)
                        .setContentText(message)
                        .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                        .setAutoCancel(true)
                        .setContentIntent(pendingIntent)
                        .setDefaults(NotificationCompat.DEFAULT_ALL);

        if (imageUrl != null && !imageUrl.isEmpty()) {
            Glide.with(this)
                    .asBitmap()
                    .load(imageUrl)
                    .into(new SimpleTarget<Bitmap>() {
                        @Override
                        public void onResourceReady(
                                @NonNull Bitmap bitmap,
                                @Nullable Transition<? super Bitmap> transition) {

                            NotificationCompat.BigPictureStyle style =
                                    new NotificationCompat.BigPictureStyle()
                                            .bigPicture(bitmap)
                                            .bigLargeIcon((Bitmap) null);

                            builder.setStyle(style);
                            builder.setLargeIcon(bitmap);

                            showNotification(notificationId, builder);
                        }

                        @Override
                        public void onLoadFailed(
                                @Nullable android.graphics.drawable.Drawable errorDrawable) {
                            showNotification(notificationId, builder);
                        }
                    });
        } else {
            showNotification(notificationId, builder);
        }
    }

    /**
     * Posts the built notification using NotificationManagerCompat.
     * Checks for POST_NOTIFICATIONS permission (required on Android 13+) before posting.
     *
     * @param notificationId unique ID for this notification instance
     * @param builder        the fully configured NotificationCompat.Builder
     */
    private void showNotification(int notificationId,
                                  NotificationCompat.Builder builder) {

        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
        ) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        NotificationManagerCompat.from(this)
                .notify(notificationId, builder.build());
    }

    /**
     * Creates the notification channel required for Android 8.0 (Oreo) and above.
     * Channel is configured with HIGH importance, lights, and vibration enabled.
     * Safe to call multiple times — the system ignores duplicate channel creation.
     */
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel =
                    new NotificationChannel(
                            CHANNEL_ID,
                            "Big Picture Notifications",
                            NotificationManager.IMPORTANCE_HIGH
                    );

            channel.setDescription("Large image notifications");
            channel.enableLights(true);
            channel.enableVibration(true);

            getSystemService(NotificationManager.class)
                    .createNotificationChannel(channel);
        }
    }
}
