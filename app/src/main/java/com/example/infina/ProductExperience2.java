package com.example.infina;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.clevertap.android.sdk.CleverTapAPI;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ProductExperience2 extends AppCompatActivity {

    private static final String TAG = "ProductExperience2";
    private CleverTapAPI clevertapDefaultInstance;
    private LinearLayout parentLayout;

    // Default fallback order
    private static final Map<String, Integer> PayBillSortOrder = new LinkedHashMap<>();
    static {
        PayBillSortOrder.put("Fastag", 1);
        PayBillSortOrder.put("Recharge", 2);
        PayBillSortOrder.put("Electricity", 3);
        PayBillSortOrder.put("DTH", 4);
        PayBillSortOrder.put("Broadband", 5);
        PayBillSortOrder.put("PipedGas", 6);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_product_experience2);

        parentLayout = findViewById(R.id.parentLayout);
        clevertapDefaultInstance = CleverTapAPI.getDefaultInstance(getApplicationContext());
    }

    @Override
    protected void onResume() {
        super.onResume();

        Log.d(TAG, "onResume executed PE2 = " + clevertapDefaultInstance.getVariableValue("Pay Bills"));

        Map<String, Integer> payBill = null;
        Object payBillObj = clevertapDefaultInstance.getVariableValue("Pay Bills");

        if (payBillObj instanceof Map) {
            try {
                //noinspection unchecked
                Map<String, Object> rawMap = (Map<String, Object>) payBillObj;
                payBill = convertValuesToInteger(rawMap);
            } catch (Exception e) {
                Log.e(TAG, "Failed to cast or convert pay bill object", e);
            }
        }

        Map<String, Integer> finalSortOrder = (payBill != null) ? payBill : PayBillSortOrder;
        Log.d(TAG, "Final Pay Bill Sort Order: " + finalSortOrder.toString());

        reorderPayBillLayout(finalSortOrder);
    }

    private Map<String, Integer> convertValuesToInteger(Map<String, Object> map) {
        if (map == null) return null;

        Map<String, Integer> resultMap = new HashMap<>();
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            Object value = entry.getValue();
            try {
                if (value instanceof Double) {
                    int intValue = ((Double) value).intValue();
                    resultMap.put(entry.getKey(), intValue);
                    Log.v(TAG, entry.getKey() + ": " + value + " -> " + intValue);
                } else if (value instanceof Integer) {
                    resultMap.put(entry.getKey(), (Integer) value);
                } else {
                    Log.w(TAG, "Unsupported type for key: " + entry.getKey() + " - " + value.getClass());
                }
            } catch (Exception e) {
                Log.e(TAG, "Error converting value for key: " + entry.getKey(), e);
            }
        }
        return resultMap;
    }

    private void reorderPayBillLayout(Map<String, Integer> sortOrder) {
        // Gather current views
        Log.d(TAG, "Sort Order to use: " + sortOrder);
        Map<String, View> payBillViews = new HashMap<>();
        for (String key : PayBillSortOrder.keySet()) {
            int resID = getResources().getIdentifier(key, "id", getPackageName());
            View billView = findViewById(resID);
            if (billView != null) {
                payBillViews.put(key, billView);
            }
        }

        // Remove all current views from parent layout (except heading and divider)
        int startIndex = 3; // after title, "View All", and the divider line
        while (parentLayout.getChildCount() > startIndex) {
            parentLayout.removeViewAt(startIndex);
        }

        // Sort and re-add views
        List<Map.Entry<String, Integer>> sortedEntries = new ArrayList<>(sortOrder.entrySet());
        Collections.sort(sortedEntries, Comparator.comparingInt(Map.Entry::getValue));

        for (Map.Entry<String, Integer> entry : sortedEntries) {
            String id = entry.getKey();
            View v = payBillViews.get(id);
            if (v != null) {
                // Detach view if still attached
                if (v.getParent() != null && v.getParent() instanceof ViewGroup) {
                    ((ViewGroup) v.getParent()).removeView(v);
                }
                parentLayout.addView(v);
            }
        }
    }
}
