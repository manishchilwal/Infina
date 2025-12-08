package com.example.infina;

import android.app.Application;
import android.util.Log;

import com.clevertap.android.pushtemplates.PushTemplateNotificationHandler;
import com.clevertap.android.sdk.ActivityLifecycleCallback;
import com.clevertap.android.sdk.CleverTapAPI;
import com.clevertap.android.sdk.interfaces.NotificationHandler;
import com.clevertap.android.sdk.interfaces.OnInitCleverTapIDListener;
import com.clevertap.android.sdk.pushnotification.CTPushNotificationListener;
import com.google.firebase.analytics.FirebaseAnalytics;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class MyApplication extends Application implements CTPushNotificationListener {

    private static CleverTapAPI cleverTapAPI;
    private static FirebaseAnalytics mFirebaseAnalytics;

    @Override
    public void onCreate() {
        // Register CleverTap activity lifecycle
        ActivityLifecycleCallback.register(this);
        super.onCreate();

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

        // Example: For non-Latin text / Hebrew
        // updateSingleUserProperty("LanguagePreference", "א ב ג ד ה ו ז ח ט י כ ל מ נ ס ע פ צ ק ר ש ת");
    }

    /**
     * Helper method to update a single user property in CleverTap
     * with explicit UTF-8 encoding.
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

    // Callback for push in Killed State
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
