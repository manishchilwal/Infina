package com.example.infina;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.clevertap.android.sdk.CleverTapAPI;
import com.clevertap.android.sdk.inbox.CTInboxMessage;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;

/**
 * Custom App Inbox screen that displays CleverTap inbox messages in a tabbed layout.
 * Tabs: All, Transaction, Promotion, Offers, Regulatory, Request.
 * Messages are categorized by tag using {@link DataHandler} and rendered via {@link InboxAdapter}.
 * The active tab card is highlighted with the primary brand color;
 * switching tabs re-creates the adapter with the filtered message list.
 */
public class CustomAppInbox extends AppCompatActivity {

    private RecyclerView recyclerView;
    private InboxAdapter inboxAdapter;
    private TextView inboxCountView;

    private DataHandler dataHandler;
    private CleverTapAPI cleverTapDefaultInstance;

    private MaterialCardView lastSelectedCard;
    private int selectedColor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_custom_app_inbox);


        recyclerView = findViewById(R.id.recyclerView);
        inboxCountView = findViewById(R.id.inboxCountView);

        // Initialize colors
        selectedColor = getResources().getColor(R.color.bank_dark_primary);

        // Initialize MaterialCardViews
        MaterialCardView allInboxButton = findViewById(R.id.all_tabs_Button);
        MaterialCardView transactionInboxButton = findViewById(R.id.transaction_tab_Button);
        MaterialCardView promotionInboxButton = findViewById(R.id.promotion_tab_Button);
        MaterialCardView requestInboxButton = findViewById(R.id.request_tab_Button);
        MaterialCardView regulatoryInboxButton = findViewById(R.id.regulatory_tab_Button);
        MaterialCardView offersInboxButton = findViewById(R.id.offers_tab_Button);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        cleverTapDefaultInstance = CleverTapAPI.getDefaultInstance(getApplicationContext());

        if (cleverTapDefaultInstance != null) {
            int inboxCount = cleverTapDefaultInstance.getInboxMessageCount();
            inboxCountView.setText(String.valueOf(inboxCount));

            ArrayList<CTInboxMessage> inboxMessages = cleverTapDefaultInstance.getAllInboxMessages();

            dataHandler = new DataHandler();
            dataHandler.categorizeMessages(inboxMessages);

            // Initialize adapter with all inbox messages initially
            inboxAdapter = new InboxAdapter(dataHandler.getAllInboxMessages(), cleverTapDefaultInstance);
            recyclerView.setAdapter(inboxAdapter);

            // Set initial selected state
            lastSelectedCard = allInboxButton;
            setSelectedState(allInboxButton, R.id.all_tabs_text);

            // Click listeners for each tab
            transactionInboxButton.setOnClickListener(v -> handleTabClick(transactionInboxButton, dataHandler.getTransactionInboxMessages(), R.id.transaction_tab_text));
            allInboxButton.setOnClickListener(v -> handleTabClick(allInboxButton, dataHandler.getAllInboxMessages(), R.id.all_tabs_text));
            promotionInboxButton.setOnClickListener(v -> handleTabClick(promotionInboxButton, dataHandler.getPromotionInboxMessages(), R.id.promotion_tab_text));
            offersInboxButton.setOnClickListener(v -> handleTabClick(offersInboxButton, dataHandler.getOffersInboxMessages(), R.id.offers_tab_text));
            regulatoryInboxButton.setOnClickListener(v -> handleTabClick(regulatoryInboxButton, dataHandler.getRegulatoryInboxMessages(), R.id.regulatory_tab_text));
            requestInboxButton.setOnClickListener(v -> handleTabClick(requestInboxButton, dataHandler.getRequestInboxMessages(), R.id.request_tab_text));
        }
    }

    /**
     * Handles a tab card click: switches the RecyclerView to display the filtered message list
     * and updates the visual selected/unselected state of the cards.
     * No-op if the same tab is tapped again.
     *
     * @param clickedCard the tab card that was tapped
     * @param messages    the filtered list of inbox messages for this tab
     * @param textViewId  the resource ID of the label TextView inside the clicked card
     */
    private void handleTabClick(MaterialCardView clickedCard, ArrayList<CTInboxMessage> messages, int textViewId) {
        if (lastSelectedCard != clickedCard) {
            inboxAdapter = new InboxAdapter(messages, cleverTapDefaultInstance);
            recyclerView.setAdapter(inboxAdapter);

            setSelectedState(clickedCard, textViewId);
            setUnselectedState(lastSelectedCard, getTextViewIdForCard(lastSelectedCard));
            lastSelectedCard = clickedCard;
        }
    }

    /**
     * Applies the selected visual style to a tab card: sets the background to the primary brand color
     * and the label text to white.
     *
     * @param cardView   the tab card to mark as selected
     * @param textViewId the resource ID of the label TextView inside the card
     */
    private void setSelectedState(MaterialCardView cardView, int textViewId) {
        cardView.setBackgroundTintList(ColorStateList.valueOf(selectedColor));
        TextView textView = findTextViewInsideCard(cardView, textViewId);
        if (textView != null) {
            textView.setTextColor(getResources().getColor(android.R.color.white));
        }
    }

    /**
     * Reverts a tab card to the unselected style: white background with the primary brand color text.
     *
     * @param cardView   the tab card to mark as unselected
     * @param textViewId the resource ID of the label TextView inside the card
     */
    private void setUnselectedState(MaterialCardView cardView, int textViewId) {
        cardView.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(android.R.color.white)));
        TextView textView = findTextViewInsideCard(cardView, textViewId);
        if (textView != null) {
            textView.setTextColor(selectedColor);
        }
    }

    /**
     * Finds and returns a TextView inside a MaterialCardView by resource ID.
     *
     * @param cardView   the card to search within
     * @param textViewId the resource ID of the target TextView
     * @return the found TextView, or null if not found
     */
    private TextView findTextViewInsideCard(MaterialCardView cardView, int textViewId) {
        return cardView.findViewById(textViewId);
    }

    /**
     * Maps a tab card view to its corresponding label TextView resource ID.
     * Falls back to {@code R.id.all_tabs_text} for any unrecognized card.
     *
     * @param cardView the tab card whose label ID is needed
     * @return the resource ID of the label TextView for the given card
     */
    private int getTextViewIdForCard(MaterialCardView cardView) {
        if (cardView.getId() == R.id.all_tabs_Button) {
            return R.id.all_tabs_text;
        } else if (cardView.getId() == R.id.transaction_tab_Button) {
            return R.id.transaction_tab_text;
        } else if (cardView.getId() == R.id.promotion_tab_Button) {
            return R.id.promotion_tab_text;
        } else if (cardView.getId() == R.id.request_tab_Button) {
            return R.id.request_tab_text;
        } else if (cardView.getId() == R.id.regulatory_tab_Button) {
            return R.id.regulatory_tab_text;
        } else if (cardView.getId() == R.id.offers_tab_Button) {
            return R.id.offers_tab_text;
        } else {
            return R.id.all_tabs_text; // Default to all_tabs_text if no specific match
        }
    }
}