package com.example.infina;

import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.location.Location;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.util.Base64;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import com.clevertap.android.sdk.interfaces.OnInitCleverTapIDListener;
import com.singular.sdk.*;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.clevertap.android.sdk.CleverTapAPI;
import com.clevertap.android.sdk.InAppNotificationButtonListener;
import com.clevertap.android.sdk.PushPermissionResponseListener;
import com.clevertap.android.sdk.displayunits.DisplayUnitListener;
import com.clevertap.android.sdk.displayunits.model.CleverTapDisplayUnit;
import com.clevertap.android.sdk.inapp.CTLocalInApp;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.HashMap;

public class LoginActivity extends AppCompatActivity implements InAppNotificationButtonListener, DisplayUnitListener {

    private EditText usernameField, passwordField;
    private Button loginButton, signupButton;
    private DatabaseHelper dbHelper;
    CleverTapAPI clevertapDefaultInstance;
    JSONObject jsonObject;
    private static final String CHANNEL_ID = "manishTest";
    private static final String TAG = "MainActivity";
    private static int occurance = 0;
    public boolean premium_enabled = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        //Setting Debug
        CleverTapAPI.setDebugLevel(CleverTapAPI.LogLevel.VERBOSE);
        clevertapDefaultInstance = CleverTapAPI.getDefaultInstance(getApplicationContext());

        //Singular Implementation
        SingularConfig singularConfig = getSingularConfig();
        Singular.init(this, singularConfig);
        clevertapDefaultInstance.getCleverTapID(new OnInitCleverTapIDListener() {
            @Override
            public void onInitCleverTapID(final String cleverTapID) {
                // Callback on main thread
                Singular.setGlobalProperty("CLEVERTAPID", cleverTapID, true);
            }
        });

        Singular.event("Test_Event");











        Object variableValue = clevertapDefaultInstance.getVariableValue("premium_enabled");
        if (variableValue instanceof Boolean) {
            premium_enabled = (Boolean) variableValue;
        } else {
            // Keep the default value as false
            Log.d(TAG, "premium_enabled not set for this user. Using default: false");
        }


        // Switch launcher icon based on premium_enabled
        switchLauncherIcon(premium_enabled);



        //Listener for InApp
        clevertapDefaultInstance.setInAppNotificationButtonListener(this);

        Location location = clevertapDefaultInstance.getLocation();
        //Lat-Long Value
        clevertapDefaultInstance.setLocation(location);
        //City Level Location
        clevertapDefaultInstance.enableDeviceNetworkInfoReporting(true);
        //Push Permission Response Listener
        //clevertapDefaultInstance.registerPushPermissionNotificationResponseListener(this);



        // Initialize DatabaseHelper instance
        dbHelper = new DatabaseHelper(this);

        usernameField = findViewById(R.id.username_field);
        passwordField = findViewById(R.id.password_field);
        loginButton = findViewById(R.id.login_button);
        signupButton = findViewById(R.id.signup_button);

        // Check if the user has already logged in today
        if (isUserLoggedInToday()) {
            // If user has logged in today, go directly to MainActivity
            String username = getStoredUsername();
            Intent intent = new Intent(LoginActivity.this, MainActivity.class);
            intent.putExtra("username", username); // Pass the username to MainActivity
            startActivity(intent);
            finish();
        }

        // Apply the beautiful UI conditionally
        if (premium_enabled == true) {
            applyBeautifulUI();
        }

        loginButton.setOnClickListener(v -> {
            // Get input values
            String username = usernameField.getText().toString().trim();
            String password = passwordField.getText().toString().trim();

            // Validate inputs
            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(LoginActivity.this, "Please enter both username and password", Toast.LENGTH_SHORT).show();
                return;
            }

            // Check if user credentials are valid
            User user = dbHelper.getUser(username, password);
            if (user != null) {
                // Store the login details in SharedPreferences
                storeLoginDetails(username);

                // Prepare the profile data for CleverTap
                HashMap<String, Object> profileUpdate = new HashMap<>();
                profileUpdate.put("Identity", user.username);  // The user's identity (username)
                profileUpdate.put("Email", user.email);        // The user's email
                profileUpdate.put("Phone", user.phone);        // The user's phone number
                profileUpdate.put("Name", user.name);          // The user's name

                // Call CleverTap's onUserLogin method to log the user in
                clevertapDefaultInstance.onUserLogin(profileUpdate);

                Log.v("Login Activity","Profile Data: " + profileUpdate);

                // User found, proceed to the main activity
                Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                intent.putExtra("username", username); // Pass the username to MainActivity
                startActivity(intent);
                finish(); // Optionally, finish the login activity
            } else {
                Toast.makeText(LoginActivity.this, "Invalid credentials", Toast.LENGTH_SHORT).show();
            }
        });

        signupButton.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, SignupActivity.class);
            startActivity(intent);
        });
    }





    //Singular Implementation

    SingularConfig getSingularConfig() {
        SingularConfig config = new SingularConfig("key", "secret").withSingularLink(getIntent(), new SingularLinkHandler() {
            @Override
            public void onResolved(SingularLinkParams params) {
                String deeplink = params.getDeeplink();
                Log.d("SingularLink", "Deeplink: " + (deeplink != null ? deeplink : "null"));

                if (deeplink != null && deeplink.contains("ct_msg_id")) {
                    Uri uri = Uri.parse(deeplink);
                    String ctMsgId = uri.getQueryParameter("ct_msg_id");

                    if (ctMsgId != null) {
                        String dateSuffix = new java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.getDefault())
                                .format(new java.util.Date());
                        Bundle bundle = new Bundle();
                        bundle.putString("wzrk_acct_id", "R5K-486-ZW7Z");   // your CleverTap account ID
                        bundle.putString("wzrk_id", ctMsgId + "_20251024");
                        bundle.putString("wzrk_c2a", "https://divyekant.sng.link/Bown1/9tv1?_dl=infina%3A%2F%2Ftest%3Fscreen%3Dwelcome%26ct_msg_id%3D1761339957");
                        bundle.putString("wzrk_pivot","wzrk_default");
                        bundle.putString("wzrk_pn", "true");

                        Log.d("CT Event", "Triggering CT pushNotificationClickedEvent for " + ctMsgId);

                        if (clevertapDefaultInstance != null) {
                            clevertapDefaultInstance.pushNotificationClickedEvent(bundle);
                        } else {
                            Log.e("CT Event", "CleverTap instance not found");
                        }
                    }
                }
            }

        });

        config.withCustomUserId("manishlogin");
        return config;
   }

    private boolean isUserLoggedInToday() {
        SharedPreferences sharedPreferences = getSharedPreferences("user_pref", MODE_PRIVATE);
        String lastLoginDate = sharedPreferences.getString("last_login_date", "");
        String currentDate = getCurrentDate();

        // If last login date is today's date, user has already logged in today
        return currentDate.equals(lastLoginDate);
    }

    private String getStoredUsername() {
        SharedPreferences sharedPreferences = getSharedPreferences("user_pref", MODE_PRIVATE);
        return sharedPreferences.getString("username", "");
    }

    private void storeLoginDetails(String username) {
        SharedPreferences sharedPreferences = getSharedPreferences("user_pref", MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();

        editor.putString("username", username);
        editor.putString("last_login_date", getCurrentDate()); // Store today's date
        editor.apply();
    }


//    private void initSingularSDK() {
//        Log.d("SingularLink init checked", "Deeplink: ");
//        SingularConfig config = new SingularConfig("divyekant_a545dc1d", "790a4a5262be5317a364daee905bcc38")
//
//
//        try {
//            Singular.init(getApplicationContext(), config);
//            Log.d("Singular", "SDK initialized successfully");
//        } catch (Exception e) {
//            Log.e("Singular", "SDK initialization failed: " + e.getMessage());
//        }
//    }
    //Handle callbacks
    @Override
    public void onInAppButtonClick(HashMap<String, String> hashMap) {
        if(hashMap != null && "share_wrapped".equals(hashMap.get("actionType"))) {
            String base64Image = hashMap.get("imageData");

            try {
                byte[] decodedBytes = Base64.decode(base64Image.replaceFirst("^data:image/png;base64,", ""), Base64.DEFAULT);
                Bitmap bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);

                // Save to app's external files directory (doesn't need permissions)
                File picturesDir = new File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "shared");
                picturesDir.mkdirs();
                File file = new File(picturesDir, "wrapped_" + System.currentTimeMillis() + ".png");

                FileOutputStream stream = new FileOutputStream(file);
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream);
                stream.close();

                // Use FileProvider to get a content URI
                Uri contentUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);

                Intent shareIntent = new Intent(Intent.ACTION_SEND);
                shareIntent.setType("image/png");
                shareIntent.putExtra(Intent.EXTRA_STREAM, contentUri);
                shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(Intent.createChooser(shareIntent, "Share via"));

            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        if (hashMap != null) {
            // Retrieve the custom URL from the hashmap
            String customUrl = hashMap.get("customUrl");

            if (customUrl != null && !customUrl.isEmpty()) {
                try {
                    // Create an intent with the deep link URL
                    Uri deepLinkUri = Uri.parse(customUrl);
                    Intent intent = new Intent(Intent.ACTION_VIEW, deepLinkUri);

                    // Check if there's an activity that can handle this intent to prevent crashes
                    if (intent.resolveActivity(getPackageManager()) != null) {
                        startActivity(intent);
                    } else {
                        // Log if no activity can handle the deep link
                        Log.d("InAppButtonClickData", "No activity found to handle the deep link URL: " + customUrl);
                    }
                } catch (Exception e) {
                    // Catch potential exceptions for invalid URLs
                    Log.e("InAppButtonClickData", "Error processing the deep link: " + e.getMessage());
                }
            } else {
                // Log if the customUrl is missing or empty
                Log.d("InAppButtonClickData", "customUrl is missing or empty.");
            }
        } else {
            // Log if the hashmap is null
            Log.d("InAppButtonClickData", "No data received.");
        }
    }

    @Override
    protected void onNewIntent(final Intent intent) {
        super.onNewIntent(intent);
        /**
         * On Android 12, Raise notification clicked event when Activity is already running in activity backstack
         */
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Bundle extras = intent.getExtras();
            clevertapDefaultInstance.pushNotificationClickedEvent(extras);
            Log.d("NotificationClick", "Notification clicked in foreground/background.");

            if (extras != null) {
                for (String key : extras.keySet()) {
                    Object value = extras.get(key);
                    Log.d("NotificationData", "Key: " + key + ", Value: " + String.valueOf(value));
                }
            } else {
                Log.d("NotificationData", "Intent extras are null.");
            }
        }
    }

    private String getCurrentDate() {
        // Format the current date as YYYY-MM-DD
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault());
        java.util.Date date = new java.util.Date();
        return sdf.format(date);
    }

    private void applyBeautifulUI() {
        // Set the gradient background dynamically
        findViewById(android.R.id.content).setBackgroundResource(R.drawable.background_gradient);

        // Update button styles
        loginButton.setBackgroundColor(getResources().getColor(R.color.colorBeautifulPrimary));
        signupButton.setBackgroundColor(getResources().getColor(R.color.colorBeautifulAccent));

        // Update text colors and sizes for buttons
        loginButton.setTextColor(getResources().getColor(R.color.colorBeautifulText));
        signupButton.setTextColor(getResources().getColor(R.color.colorBeautifulText));

        // Update EditText styles
        usernameField.setBackgroundResource(R.drawable.edittext_bg_beautiful);
        passwordField.setBackgroundResource(R.drawable.edittext_bg_beautiful);
    }

    @Override
    protected void onResume() {
        super.onResume();

        // Fetch the latest value of premium_enabled from CleverTap variables
        Object variableValue = clevertapDefaultInstance.getVariableValue("premium_enabled");
        boolean currentPremiumEnabled = false;
        if (variableValue instanceof Boolean) {
            currentPremiumEnabled = (Boolean) variableValue;
        }

        // Switch launcher icon based on premium_enabled
        switchLauncherIcon(currentPremiumEnabled);

        // Log the current premium_enabled value
        Log.d(TAG, "onResume executed " + clevertapDefaultInstance.getVariableValue("premium_enabled"));

        // Apply beautiful UI if premium_enabled is true, else revert to default UI if needed
        if (currentPremiumEnabled) {
            applyBeautifulUI();

        }

        // Existing promptPushPrimer logic (unchanged)
//        jsonObject = CTLocalInApp.builder()
//                .setInAppType(CTLocalInApp.InAppType.HALF_INTERSTITIAL)
//                .setTitleText("Get Notified")
//                .setMessageText("Please enable notifications on your device to use Push Notifications.")
//                .followDeviceOrientation(true)
//                .setPositiveBtnText("Allow")
//                .setNegativeBtnText("Cancel")
//                .setBackgroundColor("#" + Integer.toHexString(com.example.infina.Constants.WHITE))
//                .setBtnBorderColor("#" + Integer.toHexString(com.example.infina.Constants.BLUE))
//                .setTitleTextColor("#" + Integer.toHexString(com.example.infina.Constants.BLUE))
//                .setMessageTextColor("#" + Integer.toHexString(com.example.infina.Constants.BLACK))
//                .setBtnTextColor("#" + Integer.toHexString(com.example.infina.Constants.WHITE))
//                .setImageUrl("https://i.ibb.co/BtfMqsm/inbox.png")
//                .setBtnBackgroundColor("#" + Integer.toHexString(Constants.BLUE))
//                .build();
//
//        if (occurance == 0) {
//            clevertapDefaultInstance.promptPushPrimer(jsonObject);
//            occurance++;
//        }
    }

    private void switchLauncherIcon(boolean isPremium) {
        PackageManager pm = getPackageManager();
        String pkg = getPackageName();

        // 1. Enable the new launcher icon first
        pm.setComponentEnabledSetting(
                new ComponentName(pkg, pkg + (isPremium ? ".PremiumAlias" : ".StandardAlias")),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
        );

        // 2. Then disable the previous one
        pm.setComponentEnabledSetting(
                new ComponentName(pkg, pkg + (isPremium ? ".StandardAlias" : ".PremiumAlias")),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
        );
    }




//    @Override
//    public void onPushPermissionResponse(boolean accepted) {
//        // This method will be called based on the result of the Push Primer dialog
//        Log.v(TAG, "onPushPermissionResponse: InApp---> response() called accepted=" + accepted);
//        if (accepted) {
//            // If permission is granted, create a notification channel or perform your desired actions
//            CleverTapAPI.createNotificationChannel(getApplicationContext(), CHANNEL_ID, "Manish Test",
//                    "Testing Channel for Push Notification", NotificationManager.IMPORTANCE_HIGH, true);
//        } else {
//            // Handle the case when permission is denied (You can notify the user or proceed with other actions)
//            Log.v(TAG, "Push permission denied.");
//        }
//    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        //clevertapDefaultInstance.unregisterPushPermissionNotificationResponseListener(this);
    }

    @Override
    public void onDisplayUnitsLoaded(ArrayList<CleverTapDisplayUnit> arrayList) {

    }
}
