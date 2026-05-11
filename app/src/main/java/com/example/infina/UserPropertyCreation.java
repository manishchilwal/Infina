package com.example.infina;

import static android.content.ContentValues.TAG;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.clevertap.android.sdk.CleverTapAPI;
import com.clevertap.android.sdk.variables.callbacks.FetchVariablesCallback;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Activity for testing all CleverTap user profile property operations:
 * - Push a single key-value property (pushProfile)
 * - Set a multi-value list for a key (setMultiValuesForKey)
 * - Add values to an existing multi-value key (addMultiValuesForKey)
 * - Remove specific values from a multi-value key (removeMultiValuesForKey)
 * - Remove an entire property key from the profile (removeValueForKey)
 * After pushing a property, fetches updated remote variables twice (with a 1s delay)
 * to verify server-side variable updates triggered by the profile change.
 */
public class UserPropertyCreation extends AppCompatActivity {

    public boolean premium_enabled = false;
    private CleverTapAPI clevertapDefaultInstance;

    private Button addProperty, setMultiButton, addMultiButton, removeMultiButton, removeKeyButton;
    private Button addSetMultiValue, addAddMultiValue, addRemoveMultiValue;

    private EditText propertyKey, propertyValue;
    private EditText setMultiKey, addMultiKey, removeMultiKey, removeKey;

    private LinearLayout rootLayout;
    private LinearLayout setMultiValuesContainer, addMultiValuesContainer, removeMultiValuesContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_user_property_creation);

        clevertapDefaultInstance = CleverTapAPI.getDefaultInstance(getApplicationContext());

        // Buttons
        addProperty = findViewById(R.id.addProperty);
        setMultiButton = findViewById(R.id.setMultiButton);
        addMultiButton = findViewById(R.id.addMultiButton);
        removeMultiButton = findViewById(R.id.removeMultiButton);
        removeKeyButton = findViewById(R.id.removeKeyButton);

        addSetMultiValue = findViewById(R.id.addSetMultiValue);
        addAddMultiValue = findViewById(R.id.addAddMultiValue);
        addRemoveMultiValue = findViewById(R.id.addRemoveMultiValue);

        // Layouts
        rootLayout = findViewById(R.id.rootLayout);
        setMultiValuesContainer = findViewById(R.id.setMultiValuesContainer);
        addMultiValuesContainer = findViewById(R.id.addMultiValuesContainer);
        removeMultiValuesContainer = findViewById(R.id.removeMultiValuesContainer);

        // Input fields
        propertyKey = findViewById(R.id.propertyKeyInput);       // New field for user property key
        propertyValue = findViewById(R.id.propertyValueInput);   // New field for user property value

        setMultiKey = findViewById(R.id.setMultiKey);
        addMultiKey = findViewById(R.id.addMultiKey);
        removeMultiKey = findViewById(R.id.removeMultiKey);
        removeKey = findViewById(R.id.removeKey);

        //fetchVariables();

        setupListeners();
    }

    @Override
    protected void onResume() {
        super.onResume();

        Object variableValue = clevertapDefaultInstance.getVariableValue("premium_enabled");
        Log.d(TAG, "onResume executed. Value: " + variableValue);

        if (variableValue instanceof Boolean) {
            premium_enabled = (Boolean) variableValue;
        } else {
            premium_enabled = false;
        }

        updateUIBasedOnPremium();
    }

    /**
     * Updates the UI to reflect premium styling when premium_enabled is true.
     * Applies the premium button background to all action buttons
     * and sets the gradient background on the root layout.
     */
    private void updateUIBasedOnPremium() {
        if (premium_enabled) {
            int premiumBg = R.drawable.premium_button_bg;
            addProperty.setBackgroundResource(premiumBg);
            setMultiButton.setBackgroundResource(premiumBg);
            addMultiButton.setBackgroundResource(premiumBg);
            removeMultiButton.setBackgroundResource(premiumBg);
            removeKeyButton.setBackgroundResource(premiumBg);
            rootLayout.setBackgroundResource(R.drawable.background_gradient);
        }
    }

    /**
     * Fetches the latest remote variable values from CleverTap's server.
     * Logs the value of "Launch_New_ViewController" on success.
     * Used to verify that a profile update has triggered a variable re-evaluation.
     */
    private void fetchVariables() {
        CleverTapAPI.getDefaultInstance(this).fetchVariables(new FetchVariablesCallback() {
            @Override
            public void onVariablesFetched(boolean isSuccess) {
                if (isSuccess) {
                    Log.d("UserPropertyCreation", "✅ Variables Fetched Successfully");

                    // Fetch specific variable value
                    String launchViewController = CleverTapAPI.getDefaultInstance(UserPropertyCreation.this).getVariableValue("Launch_New_ViewController").toString();

                    Log.d("UserPropertyCreation",
                            "Launch_New_ViewController value = " + launchViewController);

                } else {
                    Log.e("UserPropertyCreation", "❌ Failed to fetch variables");
                }
            }
        });
    }


    /**
     * Registers click listeners for all action buttons on the screen.
     * Each listener reads the user inputs, validates them, and calls the corresponding
     * CleverTap profile update API (pushProfile, setMultiValues, addMultiValues,
     * removeMultiValues, or removeValueForKey).
     */
    private void setupListeners() {
        addProperty.setOnClickListener(v -> {
            String key = propertyKey.getText().toString().trim();
            String value = propertyValue.getText().toString().trim();

            if (key.isEmpty() || value.isEmpty()) {
                Toast.makeText(this, "Enter both key and value", Toast.LENGTH_SHORT).show();
                return;
            }

            HashMap<String, Object> profileUpdate = new HashMap<>();
            profileUpdate.put(key, value);

            clevertapDefaultInstance.pushProfile(profileUpdate);
            clevertapDefaultInstance.fetchVariables(new FetchVariablesCallback() {
                @Override
                public void onVariablesFetched(boolean isSuccess) {
                    if (isSuccess) {
                        Log.d("UserPropertyCreation", "✅ Variables Fetched Successfully");

                        // Fetch specific variable value
                        String launchViewController = clevertapDefaultInstance.getVariableValue("Launch_New_ViewController").toString();

                        Log.d("UserPropertyCreation",
                                "Launch_New_ViewController value = " + launchViewController);

                    } else {
                        Log.e("UserPropertyCreation", "❌ Failed to fetch variables");
                    }
                }
            });

            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                Log.d("Calling Fetch Variables","Fetch Called");
                clevertapDefaultInstance.fetchVariables(new FetchVariablesCallback() {
                    @Override
                    public void onVariablesFetched(boolean isSuccess) {
                        if (isSuccess) {
                            Log.d("UserPropertyCreation", "✅ Variables Fetched Successfully");

                            // Fetch specific variable value
                            String launchViewController = clevertapDefaultInstance.getVariableValue("Launch_New_ViewController").toString();

                            Log.d("UserPropertyCreation",
                                    "Launch_New_ViewController value = " + launchViewController);

                        } else {
                            Log.e("UserPropertyCreation", "❌ Failed to fetch variables");
                        }
                    }
                });
            }, 1_000);


            Toast.makeText(this, "User property sent!", Toast.LENGTH_SHORT).show();




            Handler handler = new Handler(Looper.getMainLooper());
            Runnable runnable = new Runnable() {
                int count = 0;

                @Override
                public void run() {
                    if (count < 2) {
                        count++;
                        fetchVariables();
                        handler.postDelayed(this, 1000);
                    }
                }
            };
            handler.post(runnable);

        });


        // Set Multi-Value Property
        addSetMultiValue.setOnClickListener(v -> addEditTextToContainer(setMultiValuesContainer));
        setMultiButton.setOnClickListener(v -> {
            String key = setMultiKey.getText().toString().trim();
            List<String> values = getAllValuesFromContainer(setMultiValuesContainer);
            if (key.isEmpty() || values.isEmpty()) {
                Toast.makeText(this, "Key or values missing", Toast.LENGTH_SHORT).show();
                return;
            }
            clevertapDefaultInstance.setMultiValuesForKey(key, new ArrayList<>(values));
            Toast.makeText(this, "Set multi-value sent", Toast.LENGTH_SHORT).show();
        });

        // Add Multi-Value(s)
        addAddMultiValue.setOnClickListener(v -> addEditTextToContainer(addMultiValuesContainer));
        addMultiButton.setOnClickListener(v -> {
            String key = addMultiKey.getText().toString().trim();
            List<String> values = getAllValuesFromContainer(addMultiValuesContainer);
            if (key.isEmpty() || values.isEmpty()) {
                Toast.makeText(this, "Key or values missing", Toast.LENGTH_SHORT).show();
                return;
            }
            clevertapDefaultInstance.addMultiValuesForKey(key, new ArrayList<>(values));
            Toast.makeText(this, "Add multi-value sent", Toast.LENGTH_SHORT).show();
        });

        // Remove Multi-Value(s)
        addRemoveMultiValue.setOnClickListener(v -> addEditTextToContainer(removeMultiValuesContainer));
        removeMultiButton.setOnClickListener(v -> {
            String key = removeMultiKey.getText().toString().trim();
            List<String> values = getAllValuesFromContainer(removeMultiValuesContainer);
            if (key.isEmpty() || values.isEmpty()) {
                Toast.makeText(this, "Key or values missing", Toast.LENGTH_SHORT).show();
                return;
            }
            clevertapDefaultInstance.removeMultiValuesForKey(key, new ArrayList<>(values));
            Toast.makeText(this, "Remove multi-value sent", Toast.LENGTH_SHORT).show();
        });

        // Remove Property by Key
        removeKeyButton.setOnClickListener(v -> {
            String key = removeKey.getText().toString().trim();
            if (key.isEmpty()) {
                Toast.makeText(this, "Enter key to remove", Toast.LENGTH_SHORT).show();
                return;
            }
            clevertapDefaultInstance.removeValueForKey(key);
            Toast.makeText(this, "Property removed", Toast.LENGTH_SHORT).show();
        });
    }

    /**
     * Dynamically adds a new EditText input field to the given container.
     * Used to allow users to specify multiple values for multi-value profile operations.
     *
     * @param container the LinearLayout to which the new EditText will be appended
     */
    private void addEditTextToContainer(LinearLayout container) {
        EditText editText = new EditText(this);
        editText.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        editText.setHint("Enter value");
        container.addView(editText);
    }

    /**
     * Collects all non-empty text values from EditText children in the given container.
     *
     * @param container the LinearLayout containing one or more EditText views
     * @return a list of trimmed, non-empty string values entered by the user
     */
    private List<String> getAllValuesFromContainer(LinearLayout container) {
        List<String> values = new ArrayList<>();
        int count = container.getChildCount();
        for (int i = 0; i < count; i++) {
            View v = container.getChildAt(i);
            if (v instanceof EditText) {
                String val = ((EditText) v).getText().toString().trim();
                if (!val.isEmpty()) {
                    values.add(val);
                }
            }
        }
        return values;
    }
}