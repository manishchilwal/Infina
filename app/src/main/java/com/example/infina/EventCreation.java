package com.example.infina;

import static android.content.ContentValues.TAG;

import android.app.AlertDialog;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

import androidx.appcompat.app.AppCompatActivity;

import com.clevertap.android.sdk.CleverTapAPI;
import com.clevertap.android.sdk.displayunits.DisplayUnitListener;
import com.clevertap.android.sdk.displayunits.model.CleverTapDisplayUnit;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;

/**
 * Activity for manually constructing and firing custom CleverTap events.
 * Allows the user to enter an event name and dynamically add up to 256 key-value properties,
 * with support for String and Integer types via a per-row type spinner.
 * Validates all fields before calling CleverTap's pushEvent.
 * Applies premium UI styling when the "premium_enabled" variable is enabled.
 */
public class EventCreation extends AppCompatActivity implements DisplayUnitListener {

//    private static final String API_URL = "https://api.clevertap.com/1/getVars";
//    private static final String ACCOUNT_ID = "R5K-486-ZW7Z";
//    private static final String PASSCODE = "ETM-AQY-SSEL";

    private CleverTapAPI clevertapDefaultInstance;
    private LinearLayout propertiesContainer;
    private int propertyCount = 0;
    private final int MAX_PROPERTIES = 256;
    public boolean premium_enabled = false;

    private Button sendEvent, addProperty;
    private LinearLayout rootLayout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_creation);

        clevertapDefaultInstance = CleverTapAPI.getDefaultInstance(getApplicationContext());

        propertiesContainer = findViewById(R.id.properties_container);
        sendEvent = findViewById(R.id.send_event);
        addProperty = findViewById(R.id.add_property);
        rootLayout = findViewById(R.id.event_creation_root);


//        FrameLayout parentLayout = new FrameLayout(this);
//
//// Create LinearLayout for content (if needed for other views)
//        LinearLayout layout = new LinearLayout(this);
//        layout.setOrientation(LinearLayout.VERTICAL);
//        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(
//                FrameLayout.LayoutParams.MATCH_PARENT,
//                FrameLayout.LayoutParams.MATCH_PARENT
//        );
//        parentLayout.addView(layout, layoutParams);
//
//// Create button programmatically
//        Button fetchButton = new Button(this);
//        fetchButton.setText("Fetch CleverTap Data");
//
//// Set button position at the bottom
//        FrameLayout.LayoutParams buttonParams = new FrameLayout.LayoutParams(
//                FrameLayout.LayoutParams.MATCH_PARENT,
//                FrameLayout.LayoutParams.WRAP_CONTENT
//        );
//        buttonParams.gravity = Gravity.BOTTOM;
//        fetchButton.setLayoutParams(buttonParams);
//
//// Add button to parent layout
//        parentLayout.addView(fetchButton);
//
//// Set the parent layout as content view
//        setContentView(parentLayout);

// Set button click listener
//        fetchButton.setOnClickListener(new View.OnClickListener() {
//            @Override
//            public void onClick(View view) {
//                fetchCleverTapData();
//            }
//        });

        addProperty.setOnClickListener(v -> {
            if (propertyCount < MAX_PROPERTIES) {
                addPropertyField();
                propertyCount++;
            } else {
                Toast.makeText(this, "Max 256 properties allowed", Toast.LENGTH_SHORT).show();
            }
        });

        sendEvent.setOnClickListener(v -> {
            String event = ((EditText) findViewById(R.id.event_name)).getText().toString().trim();
            if (event.isEmpty()) {
                Toast.makeText(this, "Event name required", Toast.LENGTH_SHORT).show();
                return;
            }

            HashMap<String, Object> eventData = new HashMap<>();

            for (int i = 0; i < propertiesContainer.getChildCount(); i++) {
                View view = propertiesContainer.getChildAt(i);
                if (view instanceof LinearLayout) {
                    LinearLayout row = (LinearLayout) view;

                    EditText keyView = (EditText) row.getChildAt(0);
                    EditText valueView = (EditText) row.getChildAt(1);
                    Spinner typeSpinner = (Spinner) row.getChildAt(2);

                    String key = keyView.getText().toString().trim();
                    String value = valueView.getText().toString().trim();
                    String type = typeSpinner.getSelectedItem().toString();

                    if (key.isEmpty() || value.isEmpty()) {
                        Toast.makeText(this, "Property fields cannot be empty", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    try {
                        if (type.equals("Integer")) {
                            if (!value.matches("-?\\d+")) {
                                Toast.makeText(this, "Value for " + key + " must be a number", Toast.LENGTH_SHORT).show();
                                return;
                            }
                            eventData.put(key, Integer.parseInt(value));
                        } else {
                            eventData.put(key, value);
                        }
                    } catch (Exception e) {
                        Toast.makeText(this, "Error parsing value for: " + key, Toast.LENGTH_SHORT).show();
                        return;
                    }
                }
            }

            clevertapDefaultInstance.pushEvent(event, eventData);
            Toast.makeText(this, "Event sent successfully!", Toast.LENGTH_SHORT).show();
        });




    }


//    private void fetchCleverTapData() {
//        new Thread(() -> {
//            try {
//                // Create JSON body
//                JSONObject jsonBody = new JSONObject();
//                jsonBody.put("identity", "someuserdata");  // Replace with actual user data
//                jsonBody.put("includeDefaults", false);
//
//                // Setup connection
//                URL url = new URL(API_URL);
//                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
//                conn.setRequestMethod("POST");
//                conn.setRequestProperty("Content-Type", "application/json");
//                conn.setRequestProperty("X-CleverTap-Account-Id", ACCOUNT_ID);
//                conn.setRequestProperty("X-CleverTap-Passcode", PASSCODE);
//                conn.setDoOutput(true);
//
//                // Send request body
//                OutputStream os = conn.getOutputStream();
//                os.write(jsonBody.toString().getBytes("UTF-8"));
//                os.close();
//
//                // Read response
//                InputStream is = conn.getInputStream();
//                BufferedReader reader = new BufferedReader(new InputStreamReader(is));
//                StringBuilder response = new StringBuilder();
//                String line;
//                while ((line = reader.readLine()) != null) {
//                    response.append(line);
//                }
//                reader.close();
//                conn.disconnect();
//
//                // Show the response in a popup
//                runOnUiThread(() -> showPopup(response.toString()));
//
//            } catch (Exception e) {
//                runOnUiThread(() -> showPopup("Error: " + e.getMessage()));
//            }
//        }).start();
//    }
//
//    private void showPopup(String message) {
//        new AlertDialog.Builder(this)
//                .setTitle("API Response")
//                .setMessage(message)
//                .setPositiveButton("OK", null)
//                .show();
//    }

    @Override
    protected void onResume() {
        super.onResume();

        Log.d(TAG, "onResume executed "+ clevertapDefaultInstance.getVariableValue("premium_enabled"));

        Object variableValue = clevertapDefaultInstance.getVariableValue("premium_enabled");
        if (variableValue instanceof Boolean) {
            premium_enabled = (Boolean) variableValue;
        } else {
            Log.d(TAG, "premium_enabled not set for this user. Using default: false");
            premium_enabled = false;
        }

        // Apply premium UI if enabled
        if (premium_enabled) {
            sendEvent.setBackgroundResource(R.drawable.premium_button_bg);
            addProperty.setBackgroundResource(R.drawable.premium_button_bg);
            rootLayout.setBackgroundResource(R.drawable.background_gradient);
        }
        // No else - keep default UI if not premium
    }

    /**
     * Dynamically adds a new property row to the properties container.
     * Each row contains a Key EditText, a Value EditText, and a type Spinner (String/Integer).
     * Rows are laid out horizontally with equal weight.
     */
    private void addPropertyField() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setPadding(8, 8, 8, 8);

        EditText propName = new EditText(this);
        propName.setHint("Key");
        propName.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        EditText propValue = new EditText(this);
        propValue.setHint("Value");
        propValue.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        Spinner typeSpinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, new String[]{"String", "Integer"});
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        typeSpinner.setAdapter(adapter);
        typeSpinner.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        row.addView(propName);
        row.addView(propValue);
        row.addView(typeSpinner);
        propertiesContainer.addView(row);
    }

    @Override
    public void onDisplayUnitsLoaded(ArrayList<CleverTapDisplayUnit> arrayList) {
        Log.v("Native Display: ",""+ arrayList);
    }
}
