package com.example.infina;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.request.target.SimpleTarget;
import com.bumptech.glide.request.transition.Transition;

/**
 * Full-screen activity displayed as an immersive notification overlay.
 * Designed to appear over the lock screen and turn the screen on when triggered by a push notification.
 * Receives notification title, message, and image URL via Intent extras and renders them full-screen.
 * Tapping anywhere on the screen or the close button dismisses the activity.
 */
public class FullScreenNotificationActivity extends AppCompatActivity {

    private static final String TAG = "FullScreenNotif";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Make activity full screen - covers EVERYTHING
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN
        );

        // Show on lock screen
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED |
                            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            );
        }

        setContentView(R.layout.activity_fullscreen_notification);

        // Get data from intent
        String title = getIntent().getStringExtra("title");
        String message = getIntent().getStringExtra("message");
        String imageUrl = getIntent().getStringExtra("imageUrl");

        Log.d(TAG, "Title: " + title);
        Log.d(TAG, "Message: " + message);
        Log.d(TAG, "Image URL: " + imageUrl);

        TextView titleView = findViewById(R.id.fullscreen_title);
        TextView messageView = findViewById(R.id.fullscreen_message);
        ImageView imageView = findViewById(R.id.fullscreen_image);
        ProgressBar progressBar = findViewById(R.id.progress_bar);
        View closeButton = findViewById(R.id.close_button);

        // Set text
        if (title != null && !title.isEmpty()) {
            titleView.setText(title);
            titleView.setVisibility(View.VISIBLE);
        } else {
            titleView.setVisibility(View.GONE);
        }

        if (message != null && !message.isEmpty()) {
            messageView.setText(message);
            messageView.setVisibility(View.VISIBLE);
        } else {
            messageView.setVisibility(View.GONE);
        }

        // Load image with Glide - with better error handling
        if (imageUrl != null && !imageUrl.isEmpty()) {
            progressBar.setVisibility(View.VISIBLE);

            Glide.with(this)
                    .asBitmap()
                    .load(imageUrl)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .override(1920, 1080) // High resolution
                    .into(new SimpleTarget<Bitmap>() {
                        @Override
                        public void onResourceReady(@NonNull Bitmap bitmap,
                                                    @Nullable Transition<? super Bitmap> transition) {
                            Log.d(TAG, "Image loaded successfully");
                            progressBar.setVisibility(View.GONE);
                            imageView.setImageBitmap(bitmap);
                            imageView.setVisibility(View.VISIBLE);
                        }

                        @Override
                        public void onLoadFailed(@Nullable android.graphics.drawable.Drawable errorDrawable) {
                            Log.e(TAG, "Failed to load image from URL: " + imageUrl);
                            progressBar.setVisibility(View.GONE);
                            imageView.setVisibility(View.GONE);
                            // Show a placeholder or background color
                            findViewById(R.id.fullscreen_container).setBackgroundColor(0xFF1a1a1a);
                        }
                    });
        } else {
            Log.e(TAG, "Image URL is null or empty");
            progressBar.setVisibility(View.GONE);
            imageView.setVisibility(View.GONE);
            findViewById(R.id.fullscreen_container).setBackgroundColor(0xFF1a1a1a);
        }

        // Close button
        closeButton.setOnClickListener(v -> {
            Log.d(TAG, "Close button clicked");
            finish();
        });

        // Close on background tap
        findViewById(R.id.fullscreen_container).setOnClickListener(v -> finish());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "Activity destroyed");
    }
}