package com.example.infina;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.clevertap.android.sdk.CleverTapAPI;
import com.clevertap.android.sdk.variables.Var;
import com.clevertap.android.sdk.variables.callbacks.VariableCallback;

import java.util.HashMap;
import java.util.Map;

/**
 * Activity for testing CleverTap Product Experience (remote variables).
 * Provides buttons to:
 * - Define variables locally (schema registration)
 * - Sync variable definitions to the CleverTap dashboard
 * - Fetch the latest variable values from the server
 * - Navigate to {@link ProductExperience2} for additional variable testing
 * Displays operation status feedback in a TextView.
 */
public class ProductExperience extends AppCompatActivity {

    private CleverTapAPI cleverTap;
    private Var<Boolean> show_button;
    private TextView tvOutput;

//    public Map<String, Integer> PayBillSortOrder,paybills;
//
//    public Map<String, Map<String, Object>> SquareLayoutConfig,squarelayout;
//
//    private Var<Map<String, Integer>> paybillsVar;
//    private Var<Map<String, Map<String, Object>>> squarelayoutVar;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_experience);

        // Initialize CleverTap
        cleverTap = CleverTapAPI.getDefaultInstance(this);

        tvOutput = findViewById(R.id.tv_output);

        // Button references
        Button btnDefineVariables = findViewById(R.id.btn_define_variables);
        Button btnSyncVariables = findViewById(R.id.btn_sync_variables);
        Button btnFetchVariables = findViewById(R.id.btn_fetch_variables);
        Button btnRedirectPE2 = findViewById(R.id.btn_redirect_PE2);

        // Define variable button action
        btnDefineVariables.setOnClickListener(v -> defineVariables());

        // Sync variables button action
        btnSyncVariables.setOnClickListener(v -> syncVariables());

        // Fetch variables button action
        btnFetchVariables.setOnClickListener(v -> fetchVariables());

        // Fetch variables button action
        btnRedirectPE2.setOnClickListener(v -> {
            Intent intent = new Intent(ProductExperience.this, ProductExperience2.class);
            startActivity(intent);
        });


    }


    /**
     * Registers remote variable definitions with the CleverTap SDK.
     * Variable definitions must be declared before calling syncVariables so the
     * dashboard schema is kept in sync. Currently commented out pending re-enablement.
     */
    public void defineVariables() {
        // Define variables
        //show_button = cleverTap.defineVariable("show_button", false);

//        PayBillSortOrder = new HashMap<>();
//        PayBillSortOrder.put("Fastag", 1);
//        PayBillSortOrder.put("Recharge", 2);
//        PayBillSortOrder.put("Electricity", 3);
//        PayBillSortOrder.put("DTH", 4);
//        PayBillSortOrder.put("Broadband", 5);
//        PayBillSortOrder.put("PipedGas", 6);
//
//        SquareLayoutConfig = new HashMap<>();
//
//        Map<String, Object> square1 = new HashMap<>();
//        square1.put("isLarge", true);
//        square1.put("isVisible", true);
//
//        Map<String, Object> square2 = new HashMap<>();
//        square2.put("isLarge", false);
//        square2.put("isVisible", true);
//
//        Map<String, Object> square3 = new HashMap<>();
//        square3.put("isLarge", false);
//        square3.put("isVisible", false);
//
//        Map<String, Object> square4 = new HashMap<>();
//        square4.put("isLarge", true);
//        square4.put("isVisible", false);
//
//        SquareLayoutConfig.put("Square1", square1);
//        SquareLayoutConfig.put("Square2", square2);
//        SquareLayoutConfig.put("Square3", square3);
//        SquareLayoutConfig.put("Square4", square4);
//
//        // ❌ Don't cast directly — instead, store as Var
//        paybillsVar = cleverTap.defineVariable("Pay Bills", PayBillSortOrder);
//        squarelayoutVar = cleverTap.defineVariable("Square Layout", SquareLayoutConfig);
//
//        // ✅ Access value from Var when needed
//        paybills = paybillsVar.value();
//        squarelayout = squarelayoutVar.value();
    }

    /**
     * Syncs locally defined variable schemas to the CleverTap dashboard.
     * Should be called during development to register new variable keys.
     * Currently shows a status message without making a real sync call.
     */
    private void syncVariables() {
        // Sync variables to server
        //cleverTap.syncVariables();
        tvOutput.setText("Syncing variables to server...");
    }

    /**
     * Fetches the latest remote variable values from CleverTap's server.
     * Updates the output TextView with success or failure feedback.
     */
    private void fetchVariables() {
        // Fetch updated variables from server
        cleverTap.fetchVariables(success -> {
            if (success) {
                tvOutput.setText("Variables fetched successfully.");
            } else {
                tvOutput.setText("Failed to fetch variables.");
            }
        });
    }
}
