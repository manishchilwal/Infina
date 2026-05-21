package com.example.infina;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import com.clevertap.android.pushtemplates.PushTemplateNotificationHandler;
import com.clevertap.android.sdk.ActivityLifecycleCallback;
import com.clevertap.android.sdk.CleverTapAPI;
import com.clevertap.android.sdk.interfaces.NotificationHandler;
import com.clevertap.android.sdk.interfaces.OnInitCleverTapIDListener;
import com.clevertap.android.sdk.pushnotification.CTPushNotificationListener;
import com.google.firebase.analytics.FirebaseAnalytics;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Application-level class that serves as the entry point for the app process.
 * Responsible for:
 * - Registering CleverTap's activity lifecycle callback
 * - Initializing CleverTap and Firebase Analytics
 * - Setting up push template notification handler
 * - Syncing the CleverTap ID to Firebase as a user property for cross-platform attribution
 * - Pushing a sample UTF-8 encoded user property to CleverTap
 * - Logging active A/B test variant IDs after a 15-second startup delay
 */
public class MyApplication extends Application implements CTPushNotificationListener {

    private static CleverTapAPI cleverTapAPI;
    private static FirebaseAnalytics mFirebaseAnalytics;

    @Override
    public void onCreate() {
        // Register CleverTap activity lifecycle
        ActivityLifecycleCallback.register(this);
        super.onCreate();

        // Silent-push driven launcher-icon controller. Must run on every process
        // start including FCM-triggered wakeups so pending variants persisted
        // across deaths get re-applied.
        LauncherIconSilentPushController.getInstance().init(this);

        // Initialize CleverTap
        cleverTapAPI = CleverTapAPI.getDefaultInstance(getApplicationContext());
        cleverTapAPI.setCTPushNotificationListener(this);
        CleverTapAPI.setNotificationHandler((NotificationHandler) new PushTemplateNotificationHandler());

        // Initialize Firebase
        mFirebaseAnalytics = FirebaseAnalytics.getInstance(this);

        // Fetch CleverTap ID and send it to Firebase as a user property
        cleverTapAPI.getCleverTapID(new OnInitCleverTapIDListener() {
            @Override
            public void onInitCleverTapID(final String cleverTapID) {
                mFirebaseAnalytics.setUserProperty("ct_objectId", cleverTapID);
                Log.v("Firebase Object Value", cleverTapID);
            }
        });

        // Example: Update a single user property with UTF-8 encoding
        updateSingleUserProperty("PreferredCategory", "Café ☕ Specials");

        CleverTapAPI clevertap = CleverTapAPI.getDefaultInstance(getApplicationContext());

        new Handler(Looper.getMainLooper()).postDelayed(() -> {

            if (clevertap != null) {

                List<Map<String, Object>> activeVariants = clevertap.variants();

                Log.d("AB_TEST", "variants() called");

                if (activeVariants != null && !activeVariants.isEmpty()) {

                    for (Map<String, Object> variant : activeVariants) {
                        Object variantId = variant.get("id");

                        Log.d("AB_TEST", "Variant ID: " + variantId);

                        Toast.makeText(MyApplication.this,
                                "Variant ID: " + variantId,
                                Toast.LENGTH_LONG).show();
                    }

                } else {
                    Log.d("AB_TEST", "No active variants");
                    Toast.makeText(MyApplication.this,
                            "No Active Variants",
                            Toast.LENGTH_SHORT).show();
                }
            }

        }, 15000);  // ⬅ Increase to 15 sec for safer testing


        // Example: For non-Latin text / Hebrew
        // updateSingleUserProperty("LanguagePreference", "א ב ג ד ה ו ז ח ט י כ ל מ נ ס ע פ צ ק ר ש ת");
    }

    /**
     * Pushes a single user profile property to CleverTap with explicit UTF-8 encoding.
     * Ensures non-ASCII characters (e.g., emojis, accented letters) are preserved correctly.
     *
     * @param key   the CleverTap profile property name
     * @param value the property value to set (will be UTF-8 re-encoded before pushing)
     */
    private void updateSingleUserProperty(String key, String value) {
        try {
            if (cleverTapAPI != null) {
                // Explicitly encode to UTF-8
                String encodedValue = new String(value.getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8);

                // Create a single-property map
                HashMap<String, Object> profileUpdate = new HashMap<>();
                profileUpdate.put(key, encodedValue);

                // Push to CleverTap
                cleverTapAPI.pushProfile(profileUpdate);

                Log.d("CleverTap", "Updated property: " + key + " = " + encodedValue);
            } else {
                Log.w("CleverTap", "CleverTap instance is null — property not updated");
            }
        } catch (Exception e) {
            Log.e("CleverTapError", "Error updating user property", e);
        }
    }

    /**
     * Called by CleverTap when a push notification is clicked while the app is in the killed state.
     * Logs the full notification payload key-value pairs for debugging.
     *
     * @param payload the map of notification data sent with the push
     */
    @Override
    public void onNotificationClickedPayloadReceived(HashMap<String, Object> payload) {
        Log.d("Notification Click", "Notification clicked in killed state: " + payload);
        if (payload != null && !payload.isEmpty()) {
            for (Map.Entry<String, Object> entry : payload.entrySet()) {
                Log.d("NotificationPayload", "Key: " + entry.getKey() + ", Value: " + entry.getValue());
            }
        } else {
            Log.d("NotificationPayload", "Payload is null or empty.");
        }
    }
}
