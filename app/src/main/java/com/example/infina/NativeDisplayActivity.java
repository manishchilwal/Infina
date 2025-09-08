package com.example.infina;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.clevertap.android.sdk.CleverTapAPI;
import com.clevertap.android.sdk.displayunits.DisplayUnitListener;
import com.clevertap.android.sdk.displayunits.model.CleverTapDisplayUnit;
import com.clevertap.android.sdk.displayunits.model.CleverTapDisplayUnitContent;

import java.util.ArrayList;
import java.util.HashMap;

public class NativeDisplayActivity extends AppCompatActivity implements DisplayUnitListener {

    private LinearLayout container;
    private Button showCarouselBtn, showSingleBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_native_display);

        container = findViewById(R.id.native_display_container);

        // Set the display unit listener
        CleverTapAPI.getDefaultInstance(this).setDisplayUnitListener(this);

        // Programmatically add buttons to the container
        showCarouselBtn = new Button(this);
        showCarouselBtn.setText("Show Carousel");
        showCarouselBtn.setOnClickListener(v -> triggerEvent("Carousel Message"));

        showSingleBtn = new Button(this);
        showSingleBtn.setText("Show Single");
        showSingleBtn.setOnClickListener(v -> triggerEvent("Single Message"));

        container.addView(showCarouselBtn);
        container.addView(showSingleBtn);
    }

    private void triggerEvent(String productName) {
        // Clear everything except buttons
        container.removeAllViews();
        container.addView(showCarouselBtn);
        container.addView(showSingleBtn);

        // Trigger the event with the specific product name
        HashMap<String, Object> eventdata = new HashMap<>();
        eventdata.put("productsName", productName);
        CleverTapAPI.getDefaultInstance(this).pushEvent("Native Display", eventdata);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Render the latest units again (if any) when activity resumes
        ArrayList<CleverTapDisplayUnit> units = CleverTapAPI.getDefaultInstance(this).getAllDisplayUnits();
        if (units != null) {
            updateDisplayUnits(units);
        }
    }

    @Override
    public void onDisplayUnitsLoaded(ArrayList<CleverTapDisplayUnit> units) {
        runOnUiThread(() -> updateDisplayUnits(units));
    }

    private void updateDisplayUnits(ArrayList<CleverTapDisplayUnit> units) {
        // Clear everything except buttons
        container.removeAllViews();
        container.addView(showCarouselBtn);
        container.addView(showSingleBtn);

        for (CleverTapDisplayUnit unit : units) {
            CleverTapAPI.getDefaultInstance(this).pushDisplayUnitViewedEventForID(unit.getUnitID());

            if (unit.getType().name().equalsIgnoreCase("carousel")) {
                View carouselView = getLayoutInflater().inflate(R.layout.native_display_carousel, container, false);
                RecyclerView recyclerView = carouselView.findViewById(R.id.carousel_recycler);
                recyclerView.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
                CarouselAdapter adapter = new CarouselAdapter(unit.getContents(), unit.getUnitID());
                recyclerView.setAdapter(adapter);
                container.addView(carouselView);

            } else {
                for (CleverTapDisplayUnitContent content : unit.getContents()) {
                    View view = getLayoutInflater().inflate(R.layout.native_display_card, container, false);

                    TextView title = view.findViewById(R.id.title);
                    TextView message = view.findViewById(R.id.message);
                    ImageView image = view.findViewById(R.id.image);

                    title.setText(content.getTitle());
                    message.setText(content.getMessage());
                    Glide.with(this).load(content.getMedia()).into(image);

                    view.setBackgroundColor(Color.parseColor(unit.getBgColor()));

                    view.setOnClickListener(v -> {
                        CleverTapAPI.getDefaultInstance(this).pushDisplayUnitClickedEventForID(unit.getUnitID());
                    });

                    container.addView(view);
                }
            }
        }
    }
}
