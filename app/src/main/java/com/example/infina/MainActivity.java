package com.example.infina;

import static android.content.ContentValues.TAG;

import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.clevertap.android.sdk.CTInboxListener;
import com.clevertap.android.sdk.CTInboxStyleConfig;
import com.clevertap.android.sdk.CleverTapAPI;
import com.clevertap.android.sdk.displayunits.DisplayUnitListener;
import com.clevertap.android.sdk.displayunits.model.CleverTapDisplayUnit;
import com.clevertap.android.sdk.displayunits.model.CleverTapDisplayUnitContent;
import com.clevertap.android.sdk.variables.Var;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity implements CTInboxListener, DisplayUnitListener {

    private String username;
    private TextView welcomeText;
    private ImageView profileIcon,notificationIcon;
    private CleverTapAPI clevertapDefaultInstance;
    private Button Channels;
    LinearLayout productExperience, webView, logoutbutton, eventtesting, userpropertytesting, nativedisplaybutton, htmlpagebutton;
    RelativeLayout mainLayout;
    LinearLayout footer, featureProductExperience, customappinbox, featureWebView, featureNameTest, featureEvent, featureUserProperty;

    public boolean premium_enabled = false;
    private String htmlContent;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize CleverTap instance
        clevertapDefaultInstance = CleverTapAPI.getDefaultInstance(getApplicationContext());
        clevertapDefaultInstance.setCTNotificationInboxListener(this);
        //Initialize the inbox and wait for callbacks on overridden methods
        clevertapDefaultInstance.initializeInbox();

        //native display
        clevertapDefaultInstance.setDisplayUnitListener(this);

        //fetching remote config values
        Object htmlBodyObject = clevertapDefaultInstance.getVariableValue("html_body");
        if (htmlBodyObject instanceof String) {
            htmlContent = (String) htmlBodyObject;
        } else {
            htmlContent = null; // Make it explicit
        }

        // Initialize views
        welcomeText = findViewById(R.id.welcome_text);
        profileIcon = findViewById(R.id.profile_icon);
        notificationIcon = findViewById(R.id.notificationIcon);  //app inbox
        Channels = findViewById(R.id.channel_testing_button);
        productExperience = findViewById(R.id.feature_product_experience);
        webView = findViewById(R.id.feature_webview);
        eventtesting = findViewById(R.id.event_creation_test);
        userpropertytesting = findViewById(R.id.user_property_test);
        nativedisplaybutton = findViewById(R.id.Native_Display_page);
        htmlpagebutton = findViewById(R.id.html_page_button);
        logoutbutton = findViewById(R.id.logout_button);
        customappinbox = findViewById(R.id.App_inbox_button);


        featureProductExperience = findViewById(R.id.feature_product_experience);
        featureWebView = findViewById(R.id.feature_webview);
        featureNameTest = findViewById(R.id.feature_name_test);
        featureEvent = findViewById(R.id.event_creation_test);
        featureUserProperty = findViewById(R.id.user_property_test);
        footer = findViewById(R.id.footer);
        mainLayout = findViewById(R.id.main); // RelativeLayout

        // Retrieve username from intent
        username = getIntent().getStringExtra("username");
        Log.v("User Name", username);

//        Var<String> fileVar = clevertapDefaultInstance.defineFileVariable("html_file");
//        clevertapDefaultInstance.syncVariables();

        // Fetch user's full name from database
        DatabaseHelper dbHelper = new DatabaseHelper(this);
        String name = dbHelper.getNameByUsername(username);
        Log.v("User Name:", name);

        if (name != null) {
            welcomeText.setText("Welcome, " + name);
        } else {
            welcomeText.setText("Welcome, User");
        }

//        notificationIcon.setOnClickListener(v -> {
//            Log.d("AppInbox", "Notification icon clicked!");
//        });

        customappinbox.setOnClickListener(v ->{
            Intent intent = new Intent(MainActivity.this, CustomAppInbox.class);
            startActivity(intent);
        });

        // Set up click listeners
        profileIcon.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, UserProfileActivity.class);
            intent.putExtra("username", username);
            startActivity(intent);
        });

        nativedisplaybutton.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this,NativeDisplayActivity.class );
            startActivity(intent);
        });

        productExperience.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ProductExperience.class);
            startActivity(intent);
        });

        eventtesting.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, EventCreation.class);
            startActivity(intent);
        });

        userpropertytesting.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, UserPropertyCreation.class);
            startActivity(intent);
        });

        webView.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, webViewTest.class);
            startActivity(intent);
        });

        Channels.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, UserProfileActivity.class);
            startActivity(intent);
        });

        htmlpagebutton.setOnClickListener(view -> {
            if (htmlContent != null && !htmlContent.trim().isEmpty()) {
                Log.v("htmlContent", htmlContent);
                Intent intent = new Intent(MainActivity.this, HtmlPageActivity.class);
                intent.putExtra("htmlContent", htmlContent);
                startActivity(intent);
            } else {
                Toast.makeText(this, "HTML file not yet available", Toast.LENGTH_SHORT).show();
            }
        });

        //logout
        logoutbutton.setOnClickListener(v -> logoutAndRedirectToLogin());

        // Call UI update after initial load
        updatePremiumUI();
    }

    private void logoutAndRedirectToLogin() {
        // Clear login-related shared preferences
        SharedPreferences sharedPreferences = getSharedPreferences("user_pref", MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.remove("last_login_date");
        editor.apply();


        // Redirect to login activity
        Intent intent = new Intent(MainActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK); // clear back stack
        startActivity(intent);
        finish(); // finish MainActivity so it's removed from the stack
    }


    @Override
    public void inboxDidInitialize() {
        notificationIcon.setOnClickListener(v -> {
            ArrayList<String> tabs = new ArrayList<>();
            tabs.add("Promotions");
            tabs.add("Offers"); // max 2 tabs

            CTInboxStyleConfig styleConfig = new CTInboxStyleConfig();
            styleConfig.setTabs(tabs);
            styleConfig.setFirstTabTitle("All");
            styleConfig.setTabBackgroundColor("#E3F2FD"); // Very light blue for a soft feel
            styleConfig.setSelectedTabIndicatorColor("#1976D2"); // Medium blue (Material Blue 700)
            styleConfig.setSelectedTabColor("#1976D2");
            styleConfig.setUnselectedTabColor("#607D8B"); // Blue gray for subtle contrast
            styleConfig.setBackButtonColor("#37474F"); // Dark blue-gray
            styleConfig.setNavBarTitleColor("#37474F");
            styleConfig.setNavBarColor("#BBDEFB"); // Light blue tone to match tabs
            styleConfig.setNavBarTitle("My Inbox"); // Optional emoji for personality
            styleConfig.setInboxBackgroundColor("#FFFFFF"); // Keep content area clean

            if (clevertapDefaultInstance != null) {
                clevertapDefaultInstance.showAppInbox(styleConfig);
            }
        });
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

    @Override
    public void inboxMessagesDidUpdate() {
        // Optional: Handle updates if needed
    }

    @Override
    protected void onResume() {
        super.onResume();

        //fetching remote config values
        Object htmlBodyObject = clevertapDefaultInstance.getVariableValue("html_body");
        if (htmlBodyObject instanceof String) {
            htmlContent = (String) htmlBodyObject;
        } else {
            htmlContent = null; // Make it explicit
        }

        Log.d(TAG, "onResume executed "+ clevertapDefaultInstance.getVariableValue("premium_enabled"));

        // Fetch premium_enabled variable
        Object premiumVar = clevertapDefaultInstance.getVariableValue("premium_enabled");
        if (premiumVar instanceof Boolean) {
            premium_enabled = (Boolean) premiumVar;
        } else {
            Log.d(TAG, "premium_enabled not set for this user. Using default: false");
            premium_enabled = false;
        }

        // Switch launcher icon based on premium_enabled
        switchLauncherIcon(premium_enabled);


        // Fetch your new variable for showing userpropertytesting button
        Object showUserPropertyButtonVar = clevertapDefaultInstance.getVariableValue("show_button");
        boolean showUserPropertyButton = false;  // default false

        if (showUserPropertyButtonVar instanceof Boolean) {
            showUserPropertyButton = (Boolean) showUserPropertyButtonVar;
        }

        // Show or hide userpropertytesting button based on variable
        if (true) {
            userpropertytesting.setVisibility(View.VISIBLE);
        } else {
            userpropertytesting.setVisibility(View.GONE);
        }

        // Update UI for premium user
        updatePremiumUI();
    }


    private void updatePremiumUI() {
        if (premium_enabled) {
            applyPremiumUI(mainLayout, Channels, footer,
                    featureProductExperience, featureWebView, featureNameTest, featureEvent, featureUserProperty);
        }
        // No reset here per your request - so if premium_enabled is false, UI remains as is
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

    //native display
    @Override
    public void onDisplayUnitsLoaded(ArrayList<CleverTapDisplayUnit> units) {
        LinearLayout parentLayout = findViewById(R.id.linear);
        for (CleverTapDisplayUnit unit : units) {
            for (CleverTapDisplayUnitContent contentItem : unit.getContents()) {
                String media = contentItem.getMedia();
                Log.d("Media", "Media: " + media);
                ImageView imageView = new ImageView(this);
                Glide.with(this).load(media).into(imageView);
                LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.MATCH_PARENT
                );
                imageView.setLayoutParams(layoutParams);
                parentLayout.addView(imageView);
            }
        }
    }



    private void applyPremiumUI(RelativeLayout mainLayout, Button Channels, LinearLayout footer, LinearLayout... features) {
        // Change the background of the RelativeLayout
        mainLayout.setBackgroundResource(R.drawable.background_gradient);

        // Change footer background color
        footer.setBackgroundColor(getResources().getColor(R.color.colorFooterBackground));

        // Change button background to premium
        Channels.setBackgroundResource(R.drawable.button_bg);

        // Update features to use the premium background
        for (LinearLayout feature : features) {
            feature.setBackgroundResource(R.drawable.premium_box_bg);
        }
    }
}
