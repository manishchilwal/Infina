package com.example.infina;

import android.app.Application;
import android.util.Log;

import com.clevertap.android.pushtemplates.PushTemplateNotificationHandler;
import com.clevertap.android.sdk.ActivityLifecycleCallback;
import com.clevertap.android.sdk.CleverTapAPI;
import com.clevertap.android.sdk.interfaces.NotificationHandler;
import com.clevertap.android.sdk.interfaces.OnInitCleverTapIDListener;
import com.clevertap.android.sdk.pushnotification.CTPushNotificationListener;
import com.clevertap.android.sdk.variables.Var;
import com.google.firebase.analytics.FirebaseAnalytics;

import java.util.HashMap;
import java.util.Map;

public class MyApplication extends Application implements CTPushNotificationListener {

    @Override
    public void onCreate(){
        ActivityLifecycleCallback.register(this);
        super.onCreate();
        CleverTapAPI cleverTapAPI = CleverTapAPI.getDefaultInstance(getApplicationContext());
        cleverTapAPI.setCTPushNotificationListener(this);

        CleverTapAPI.setNotificationHandler((NotificationHandler)new PushTemplateNotificationHandler());

        FirebaseAnalytics mFirebaseAnalytics = FirebaseAnalytics.getInstance(this);

        cleverTapAPI.getCleverTapID(new OnInitCleverTapIDListener() {
            @Override
            public void onInitCleverTapID(final String cleverTapID) {
                // Callback on main thread
                mFirebaseAnalytics.setUserProperty("ct_objectId", cleverTapID);
                Log.v("Firebase Object Value", cleverTapID);
            }
        });
    }

    //Callback for push in Killed State
    @Override
    public void onNotificationClickedPayloadReceived(HashMap<String, Object> payload) {
        Log.d("Notification Click", "Notification notification clicked in killed state: " + payload.toString());
        if (payload != null && !payload.isEmpty()) {
            for (Map.Entry<String, Object> entry : payload.entrySet()) {
                Log.d("NotificationPayload", "Key: " + entry.getKey() + ", Value: " + String.valueOf(entry.getValue()));
            }
        } else {
            Log.d("NotificationPayload", "Payload is null or empty.");
        }
    }
}
