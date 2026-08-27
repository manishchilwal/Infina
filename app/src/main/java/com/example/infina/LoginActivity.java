package com.example.infina;

import android.Manifest;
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
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import com.clevertap.android.sdk.interfaces.OnInitCleverTapIDListener;
import com.singular.sdk.*;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.clevertap.android.sdk.CleverTapAPI;
import com.clevertap.android.sdk.InAppNotificationButtonListener;
import com.clevertap.android.sdk.PushPermissionResponseListener;
import com.clevertap.android.sdk.displayunits.DisplayUnitListener;
import com.clevertap.android.sdk.displayunits.model.CleverTapDisplayUnit;
import com.clevertap.android.sdk.inapp.CTLocalInApp;
import com.clevertap.android.sdk.variables.Var;
import com.clevertap.android.sdk.variables.callbacks.FetchVariablesCallback;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Entry-point activity for user authentication.
 * Handles:
 * - Auto-login if the user already logged in today (persisted via SharedPreferences)
 * - Manual login with SQLite credential verification and CleverTap profile sync
 * - Singular SDK initialization with deep-link handling for CleverTap notification attribution
 * - Premium UI theming based on the "premium_enabled" CleverTap remote variable
 * - In-app notification button click handling (share image + deep-link navigation)
 * - Dynamic launcher icon switching based on premium status
 */
public class LoginActivity extends AppCompatActivity implements InAppNotificationButtonListener, DisplayUnitListener {

    private EditText usernameField, passwordField;
    private Button loginButton, signupButton, fetchVariablesButton, getVariablesButton, getVariantButton;
    private DatabaseHelper dbHelper;
    CleverTapAPI clevertapDefaultInstance;
    // New remote variable defined + synced from this app, then fetched on demand
    private Var<String> offlineSyncTestVar;

    // A/B-test variable we watch from the login (landing) page. It is defined
    // server-side, so we don't defineVariable() it here — we only fetch + read it.
    private static final String HTML_BODY_VAR = "html_body";
    // Last value we've already logged, so periodic fetches don't re-log unchanged values.
    private String lastHtmlBodyValue = null;
    // Poll fetchVariables() every 1 minute while this screen is alive.
    private static final long HTML_BODY_POLL_INTERVAL_MS = 1 * 60 * 1000L;
    private Handler htmlBodyPollHandler;
    private Runnable htmlBodyPollRunnable;

    // Variables we dump when there are no active variants; these carry the A/B payload.
    private static final String[] PROBED_VARIABLE_NAMES = {
            HTML_BODY_VAR, "premium_enabled", "testingRemoteConfig", "offlinesynctest"};

    JSONObject jsonObject;
    private static final String CHANNEL_ID = "manishTest";
    private static final String TAG = "MainActivity";
    private static int occurance = 0;
    public boolean premium_enabled = false;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    granted -> Log.d(TAG, "POST_NOTIFICATIONS granted=" + granted));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        maybeRequestNotificationPermission();

        //Setting Debug
        CleverTapAPI.setDebugLevel(CleverTapAPI.LogLevel.VERBOSE);
        clevertapDefaultInstance = CleverTapAPI.getDefaultInstance(getApplicationContext());

        // Define a brand-new variable and sync its schema up to the dashboard.
        // syncVariables() only works in CleverTap Development mode (dev/debug token).
        offlineSyncTestVar = clevertapDefaultInstance.defineVariable("offlinesynctest", "not_fetched");
        clevertapDefaultInstance.syncVariables();
        Log.d(TAG, "Defined + synced variable 'offlinesynctest' (default=not_fetched)");

        // Seed the baseline with whatever html_body value is already cached, so the
        // first fetch only logs a real change rather than the initial load.
        lastHtmlBodyValue = readHtmlBody();

        // Poll fetchVariables() every 2 minutes so a segment change is picked up + logged.
        startHtmlBodyPolling();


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


        /*
        // [INFINA-ICON] Legacy Product-Experience icon swap — replaced by silent-push alias-toggle flow on 2026-05-21.
        // Do not delete: parked for rollback. See LauncherIconSilentPushController for the new implementation.
        switchLauncherIcon(premium_enabled);
        */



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
        fetchVariablesButton = findViewById(R.id.fetch_variables_button);
        getVariablesButton = findViewById(R.id.get_variables_button);
        getVariantButton = findViewById(R.id.get_variant_button);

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

        // Debug: manually trigger the same html_body fetch-and-log flow the periodic
        // poll runs, so a click produces the identical log line on demand.
        fetchVariablesButton.setOnClickListener(v ->
                triggerHtmlBodyFetch("Manual"));

        // GetVariables: read premium_enabled's value and show it in a Toast.
        getVariablesButton.setOnClickListener(v -> {
            if (clevertapDefaultInstance == null) {
                Toast.makeText(LoginActivity.this, "CleverTap instance is null", Toast.LENGTH_LONG).show();
                return;
            }
            // getVariableValue() reads straight from the fetched store and does NOT
            // require the variable to be defined via defineVariable().
            Object value = clevertapDefaultInstance.getVariableValue("testingRemoteConfig");
            Log.d(TAG, "GetVariables -> premium_enabled=" + value);
            Toast.makeText(LoginActivity.this, "premium_enabled = " + value,
                    Toast.LENGTH_LONG).show();
        });

        // getVariant: read the active A/B variants and alert whatever variants() returns.
        getVariantButton.setOnClickListener(v -> showVariantInfo());
    }

    /**
     * Calls {@link CleverTapAPI#variants()} and shows the result in an AlertDialog.
     *
     * variants() (added in SDK 8.x) returns one Map per active A/B variant for the current
     * user, each carrying at least an "id" key with the variant's numeric ID. The list is
     * populated from the fetchVariables() response and then cached, so it stays empty until
     * a fetch has completed at least once — which is what the empty-case message explains.
     *
     * The SDK backs this with a @NonNull list and hands back an unmodifiable copy, so it
     * won't return null; we still null-check rather than assume.
     */
    private void showVariantInfo() {
        if (clevertapDefaultInstance == null) {
            showAlert("getVariant", "CleverTap instance is null");
            return;
        }

        List<Map<String, Object>> activeVariants = clevertapDefaultInstance.variants();
        Log.d(TAG, "getVariant -> variants() returned " + activeVariants);

        String message;
        if (activeVariants == null || activeVariants.isEmpty()) {
            message = "variants() returned no active variants.\n\n"
                    + "The list is filled in from the fetchVariables() response, so tap "
                    + "\"Fetch Variables\" first if you haven't this session, and check that "
                    + "this user is actually enrolled in a running experiment.\n\n"
                    + "Current remote variable values:\n\n"
                    + describeKnownVariables();
        } else {
            StringBuilder sb = new StringBuilder("variants() returned ")
                    .append(activeVariants.size()).append(" active variant(s):\n\n");
            for (int i = 0; i < activeVariants.size(); i++) {
                Map<String, Object> variant = activeVariants.get(i);
                sb.append('[').append(i).append("] id = ").append(variant.get("id")).append('\n');
                // Dump any other keys too — the payload may carry more than the documented "id".
                for (Map.Entry<String, Object> entry : variant.entrySet()) {
                    if (!"id".equals(entry.getKey())) {
                        sb.append("      ").append(entry.getKey())
                                .append(" = ").append(entry.getValue()).append('\n');
                    }
                }
            }
            message = sb.toString();
        }

        showAlert("getVariant", message);
    }

    /**
     * Dumps the current value of every remote variable this screen cares about, using
     * the same getVariableValue() read path as the GetVariables button. null means the
     * variable isn't in the fetched store for this user.
     *
     * @return one "name = value" line per variable
     */
    private String describeKnownVariables() {
        StringBuilder sb = new StringBuilder();
        for (String name : PROBED_VARIABLE_NAMES) {
            sb.append(name).append(" = ")
                    .append(clevertapDefaultInstance.getVariableValue(name))
                    .append('\n');
        }
        return sb.toString();
    }

    /**
     * Shows a dismissable AlertDialog on the main thread. Preferred over Toast for
     * variant/variable dumps, which are too long to read before a Toast disappears.
     *
     * @param title   dialog title
     * @param message body text
     */
    private void showAlert(final String title, final String message) {
        runOnUiThread(() -> new AlertDialog.Builder(LoginActivity.this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show());
    }

    /**
     * Builds and returns the Singular SDK configuration.
     * Attaches a SingularLinkHandler that intercepts deep-links containing "ct_msg_id"
     * and fires a CleverTap pushNotificationClickedEvent to attribute the click correctly.
     *
     * @return the configured {@link SingularConfig} with API key, secret, and deep-link handler
     */
    SingularConfig getSingularConfig() {
        SingularConfig config = new SingularConfig("divyekant_a545dc1d", "790a4a5262be5317a364daee905bcc38").withSingularLink(getIntent(), new SingularLinkHandler() {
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

    /**
     * Checks if the user has already completed a login session today.
     * Compares the stored "last_login_date" in SharedPreferences against today's date.
     *
     * @return true if the last login date matches today's date
     */
    private boolean isUserLoggedInToday() {
        SharedPreferences sharedPreferences = getSharedPreferences("user_pref", MODE_PRIVATE);
        String lastLoginDate = sharedPreferences.getString("last_login_date", "");
        String currentDate = getCurrentDate();

        // If last login date is today's date, user has already logged in today
        return currentDate.equals(lastLoginDate);
    }

    /**
     * Retrieves the username that was persisted during the last successful login.
     *
     * @return the stored username string, or an empty string if none exists
     */
    private String getStoredUsername() {
        SharedPreferences sharedPreferences = getSharedPreferences("user_pref", MODE_PRIVATE);
        return sharedPreferences.getString("username", "");
    }

    /**
     * Persists the username and today's date in SharedPreferences after a successful login.
     * These values are used by {@link #isUserLoggedInToday()} to enable auto-login.
     *
     * @param username the username of the successfully authenticated user
     */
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
    /**
     * Handles button click events from CleverTap in-app notifications.
     * Supports two action types:
     * 1. "share_wrapped" — decodes a Base64-encoded PNG image from the payload and shares it via the system share sheet
     * 2. Deep-link navigation — opens a custom URL from the "customUrl" key using an ACTION_VIEW intent
     *
     * @param hashMap the key-value data map provided by the in-app button
     */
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

    /**
     * Handles new intents when LoginActivity is already in the back stack.
     * On Android 12+ (API 31+), fires a CleverTap notification clicked event
     * from the intent extras and logs all payload key-value pairs.
     *
     * @param intent the new Intent delivered to this activity
     */
    @Override
    protected void onNewIntent(final Intent intent) {
        super.onNewIntent(intent);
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

    /**
     * Returns today's date formatted as "yyyy-MM-dd".
     * Used for storing and comparing login dates.
     *
     * @return formatted date string representing today
     */
    private String getCurrentDate() {
        // Format the current date as YYYY-MM-DD
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault());
        java.util.Date date = new java.util.Date();
        return sdf.format(date);
    }

    /**
     * Applies premium UI styling to the login screen.
     * Sets gradient background, updates button and text field colors to the premium theme.
     * Called when the "premium_enabled" CleverTap variable is true.
     */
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

        /*
        // [INFINA-ICON] Legacy Product-Experience icon swap — replaced by silent-push alias-toggle flow on 2026-05-21.
        // Do not delete: parked for rollback. See LauncherIconSilentPushController for the new implementation.
        switchLauncherIcon(currentPremiumEnabled);
        */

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

    /**
     * Requests POST_NOTIFICATIONS at launch on Android 13+. On older releases the
     * permission is implicit. Android suppresses the system dialog automatically
     * if the user has already denied twice, so this is safe to call on every
     * cold start.
     */
    private void maybeRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return;
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) return;
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
    }

    /**
     * Switches the app's launcher icon between the standard and premium alias.
     * Enables the target alias first, then disables the previous one to avoid
     * the app disappearing from the launcher during the transition.
     *
     * @param isPremium true to switch to the PremiumAlias icon, false for StandardAlias
     */
    private void switchLauncherIcon(boolean isPremium) {
        /*
        // [INFINA-ICON] Legacy Product-Experience icon swap — replaced by silent-push alias-toggle flow on 2026-05-21.
        // Do not delete: parked for rollback. See LauncherIconSilentPushController for the new implementation.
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
        */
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

    /**
     * Starts a repeating task that calls {@link CleverTapAPI#fetchVariables} every
     * 2 minutes. Each fetch pulls the latest server-side value; the fetch callback
     * then reads html_body via getVariableValue() and, if it changed (because the
     * user now falls into a different A/B segment), fires onHtmlBodyChanged() +
     * logs it. The first fetch runs immediately, then repeats on the interval.
     */
    private void startHtmlBodyPolling() {
        htmlBodyPollHandler = new Handler(Looper.getMainLooper());
        htmlBodyPollRunnable = new Runnable() {
            @Override
            public void run() {
                triggerHtmlBodyFetch("Periodic");
                // Schedule the next run 2 minutes later.
                htmlBodyPollHandler.postDelayed(this, HTML_BODY_POLL_INTERVAL_MS);
            }
        };
        // Kick off the first fetch right away.
        htmlBodyPollHandler.post(htmlBodyPollRunnable);
    }

    /**
     * Fires a single fetchVariables() for html_body and logs the result. Shared by the
     * periodic poll and the manual "Fetch Variables" button so both produce the same
     * log line ("<source> fetchVariables() for html_body").
     *
     * IMPORTANT: CleverTap invokes onVariablesFetched() on a background thread, so every
     * user-facing Toast here must go through toastOnUi() — calling Toast.makeText()
     * directly from the callback throws (no Looper on that thread), which is why the
     * old button handler silently died.
     *
     * @param source label identifying who triggered the fetch (e.g. "Periodic", "Manual")
     */
    private void triggerHtmlBodyFetch(final String source) {
        if (clevertapDefaultInstance == null) {
            Log.e(TAG, source + " fetchVariables() skipped — CleverTap instance is null");
            toastOnUi("CleverTap instance is null");
            return;
        }
        Log.d(TAG, source + " fetchVariables() for html_body");
        toastOnUi("fetchVariables called for html_body");
        clevertapDefaultInstance.fetchVariables(new FetchVariablesCallback() {
            @Override
            public void onVariablesFetched(boolean isSuccess) {
                String current = readHtmlBody();
                boolean changed = current != null && !current.equals(lastHtmlBodyValue);
                Log.d(TAG, source + " fetch done isSuccess=" + isSuccess
                        + " html_body=" + current + " changed=" + changed);
                // NOTE: this callback runs on a background thread — UI must be marshalled.
                toastOnUi("fetch callback fired: success=" + isSuccess
                        + " html_body=" + current);
                // Always log the fetch result so the file exists + shows cadence.
                appendHtmlBodyLog(isSuccess, lastHtmlBodyValue, current, changed);
                if (isSuccess && changed) {
                    onHtmlBodyChanged(lastHtmlBodyValue, current);
                    lastHtmlBodyValue = current;
                }
            }
        });
    }

    /**
     * Reads the current value of the server-defined html_body variable straight from
     * CleverTap's fetched store. No defineVariable() needed.
     *
     * @return the value as a String, or null if not present / instance unavailable
     */
    private String readHtmlBody() {
        if (clevertapDefaultInstance == null) return null;
        Object value = clevertapDefaultInstance.getVariableValue(HTML_BODY_VAR);
        return value != null ? String.valueOf(value) : null;
    }

    /**
     * The "value changed" hook — invoked when a fetch resolves a new html_body value.
     * The file write already happened in the fetch callback via appendHtmlBodyLog();
     * here we just surface the change on-device.
     *
     * @param oldValue the previously observed value (may be null on first capture)
     * @param newValue the newly resolved value
     */
    private void onHtmlBodyChanged(String oldValue, String newValue) {
        Log.d(TAG, "html_body changed: " + oldValue + " -> " + newValue);
        toastOnUi("html_body changed -> " + newValue);
    }

    /**
     * Shows a Toast, hopping to the main thread first. CleverTap fetch callbacks run
     * on a background thread, where Toast.makeText() throws (no Looper), so all
     * user-facing toasts from those paths must go through here.
     */
    private void toastOnUi(final String message) {
        runOnUiThread(() -> Toast.makeText(LoginActivity.this, message, Toast.LENGTH_LONG).show());
    }

    /**
     * Appends one entry (with timestamp) to the log file for every fetch, whether or
     * not the value changed — so the file always exists and shows the fetch cadence.
     * Change entries are tagged CHANGED; unchanged ones NO-CHANGE.
     * File: /Android/data/com.example.infina/files/html_body_changes.log
     *
     * @param isSuccess whether the fetch reported success
     * @param oldValue  the previously observed value (may be null on first capture)
     * @param newValue  the value read after this fetch
     * @param changed   whether newValue differs from oldValue
     */
    private void appendHtmlBodyLog(boolean isSuccess, String oldValue, String newValue, boolean changed) {
        try {
            String timestamp = new java.text.SimpleDateFormat(
                    "yyyy-MM-dd HH:mm:ss.SSS", java.util.Locale.getDefault())
                    .format(new java.util.Date());
            String line = timestamp
                    + " | fetch success=" + isSuccess
                    + " | " + (changed ? "CHANGED" : "NO-CHANGE")
                    + " | html_body: " + oldValue + " -> " + newValue + "\n";

            // getExternalFilesDir() can return null if external storage isn't mounted;
            // fall back to internal storage so we always have a valid directory.
            File dir = getExternalFilesDir(null);
            if (dir == null) dir = getFilesDir();

            File logFile = new File(dir, "html_body_changes.log");
            try (FileOutputStream fos = new FileOutputStream(logFile, true)) { // append mode
                fos.write(line.getBytes(StandardCharsets.UTF_8));
            }
            Log.d(TAG, "Logged html_body fetch to " + logFile.getAbsolutePath()
                    + " -> " + line.trim());
            toastOnUi("Wrote log: " + logFile.getAbsolutePath());
        } catch (Exception e) {
            Log.e(TAG, "Failed to write html_body log", e);
            toastOnUi("Log write FAILED: " + e);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Stop the 2-minute polling loop so it doesn't leak after the screen is gone.
        if (htmlBodyPollHandler != null && htmlBodyPollRunnable != null) {
            htmlBodyPollHandler.removeCallbacks(htmlBodyPollRunnable);
        }
        //clevertapDefaultInstance.unregisterPushPermissionNotificationResponseListener(this);
    }

    @Override
    public void onDisplayUnitsLoaded(ArrayList<CleverTapDisplayUnit> arrayList) {

    }
}
