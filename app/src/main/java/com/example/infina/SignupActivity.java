package com.example.infina;

import static android.content.ContentValues.TAG;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.clevertap.android.sdk.CleverTapAPI;

import java.util.Date;
import java.util.HashMap;

/**
 * Handles new user registration.
 * Collects name, phone, email, username, and password from the user,
 * saves the record to the local SQLite database, and creates a CleverTap profile
 * via onUserLogin with identity, contact info, and opt-in flags.
 * Applies premium UI styling when the "premium_enabled" CleverTap variable is true.
 */
public class SignupActivity extends AppCompatActivity {

    private EditText nameField, phoneField, emailField, usernameField, passwordField;
    private Button signupButton, loginRedirectButton;
    private DatabaseHelper dbHelper;
    private CleverTapAPI clevertapDefaultInstance;
    public boolean premium_enabled = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        dbHelper = new DatabaseHelper(this);

        clevertapDefaultInstance = CleverTapAPI.getDefaultInstance(getApplicationContext());
        Object variableValue = clevertapDefaultInstance.getVariableValue("premium_enabled");
        if (variableValue instanceof Boolean) {
            premium_enabled = (Boolean) variableValue;
        } else {
            Log.d(TAG, "premium_enabled not set for this user. Using default: false");
        }

        nameField = findViewById(R.id.name_field);
        phoneField = findViewById(R.id.phone_field);
        emailField = findViewById(R.id.email_field);
        usernameField = findViewById(R.id.username_signup_field);
        passwordField = findViewById(R.id.password_signup_field);
        signupButton = findViewById(R.id.signup_button);
        loginRedirectButton = findViewById(R.id.login_redirect_button);

        if (premium_enabled) {
            applyBeautifulUI();
        }

        signupButton.setOnClickListener(v -> {
            String username = usernameField.getText().toString().trim();
            String phone = phoneField.getText().toString().trim();
            String email = emailField.getText().toString().trim();
            String password = passwordField.getText().toString().trim();
            String name = nameField.getText().toString().trim();

            if (username.isEmpty() || phone.isEmpty() || email.isEmpty() || password.isEmpty() || name.isEmpty()) {
                Toast.makeText(SignupActivity.this, "Please fill in all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            if (validateSignup(username)) {
                User user = new User(username, phone, email, password, name);
                dbHelper.addUser(user);

                HashMap<String, Object> profileUpdate = new HashMap<>();
                profileUpdate.put("Identity", username);
                profileUpdate.put("Email", email);
                profileUpdate.put("Phone", phone);
                profileUpdate.put("Name", name);
                profileUpdate.put("Profile Creation Date", new Date());
                profileUpdate.put("MSG-whatsapp", true);

                clevertapDefaultInstance.onUserLogin(profileUpdate);

                Intent intent = new Intent(SignupActivity.this, MainActivity.class);
                intent.putExtra("username", username);
                startActivity(intent);
                finish();
            } else {
                Toast.makeText(SignupActivity.this, "Username already exists", Toast.LENGTH_SHORT).show();
            }
        });

        loginRedirectButton.setOnClickListener(v -> {
            Intent intent = new Intent(SignupActivity.this, LoginActivity.class);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();

        Object variableValue = clevertapDefaultInstance.getVariableValue("premium_enabled");
        boolean currentPremiumEnabled = false;
        if (variableValue instanceof Boolean) {
            currentPremiumEnabled = (Boolean) variableValue;
        }

        Log.d(TAG, "onResume executed " + clevertapDefaultInstance.getVariableValue("premium_enabled"));

        if (currentPremiumEnabled) {
            applyBeautifulUI();
        }
    }

    /**
     * Validates that the chosen username is not already taken.
     *
     * @param username the desired username entered by the user
     * @return true if the username is available, false if it already exists
     */
    private boolean validateSignup(String username) {
        return !dbHelper.checkUsernameExists(username);
    }

    /**
     * Applies premium UI styling to the signup screen.
     * Sets gradient background, enlarges the title text, and updates
     * button and input field styles to match the premium theme.
     */
    private void applyBeautifulUI() {
        findViewById(android.R.id.content).setBackgroundResource(R.drawable.background_gradient);

        TextView signupTitle = findViewById(R.id.signup_title);
        signupTitle.setTextColor(getResources().getColor(R.color.colorBeautifulText));
        signupTitle.setTextSize(32);

        signupButton.setBackgroundColor(getResources().getColor(R.color.colorBeautifulPrimary));
        signupButton.setTextColor(getResources().getColor(R.color.colorBeautifulText));

        loginRedirectButton.setBackgroundColor(getResources().getColor(R.color.colorBeautifulAccent));
        loginRedirectButton.setTextColor(getResources().getColor(R.color.colorBeautifulText));

        nameField.setBackgroundResource(R.drawable.edittext_bg_beautiful);
        phoneField.setBackgroundResource(R.drawable.edittext_bg_beautiful);
        emailField.setBackgroundResource(R.drawable.edittext_bg_beautiful);
        usernameField.setBackgroundResource(R.drawable.edittext_bg_beautiful);
        passwordField.setBackgroundResource(R.drawable.edittext_bg_beautiful);
    }
}
