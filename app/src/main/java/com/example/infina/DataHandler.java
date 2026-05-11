package com.example.infina;

import com.clevertap.android.sdk.inbox.CTInboxMessage;

import java.util.ArrayList;

/**
 * Utility class that categorizes CleverTap App Inbox messages by their tag.
 * Supported categories: offers, transaction, promotion, request, regulatory.
 * Messages with no matching tag are included only in the "all" bucket.
 * Used by {@link CustomAppInbox} to power the tabbed inbox UI.
 */
public class DataHandler {

    private final ArrayList<CTInboxMessage> allInboxMessages = new ArrayList<>();
    private final ArrayList<CTInboxMessage> transactionInboxMessage = new ArrayList<>();
    private final ArrayList<CTInboxMessage> promotionInboxMessage = new ArrayList<>();
    private final ArrayList<CTInboxMessage> requestInboxMessage = new ArrayList<>();
    private final ArrayList<CTInboxMessage> regulatoryInboxMessage = new ArrayList<>();
    private final ArrayList<CTInboxMessage> offersInboxMessage = new ArrayList<>();

    /**
     * Iterates over all inbox messages and routes each into the appropriate category list
     * based on the message's first tag. Every message is also added to {@code allInboxMessages}.
     *
     * @param inboxMessages the full list of {@link CTInboxMessage} objects from CleverTap
     */
    public void categorizeMessages(ArrayList<CTInboxMessage> inboxMessages) {
        for (CTInboxMessage message : inboxMessages) {
            String tag = message.getTags().toString().toLowerCase();

            if ("[offers]".equals(tag)) {
                offersInboxMessage.add(message);
                allInboxMessages.add(message);
            } else if ("[transaction]".equals(tag)) {
                transactionInboxMessage.add(message);
                allInboxMessages.add(message);
            } else if ("[promotion]".equals(tag)) {
                promotionInboxMessage.add(message);
                allInboxMessages.add(message);
            } else if ("[request]".equals(tag)) {
                requestInboxMessage.add(message);
                allInboxMessages.add(message);
            } else if ("[regulatory]".equals(tag)) {
                regulatoryInboxMessage.add(message);
                allInboxMessages.add(message);
            } else {
                allInboxMessages.add(message);
            }
        }
    }

    public ArrayList<CTInboxMessage> getAllInboxMessages() {
        return allInboxMessages;
    }

    public ArrayList<CTInboxMessage> getTransactionInboxMessages() {
        return transactionInboxMessage;
    }

    public ArrayList<CTInboxMessage> getPromotionInboxMessages() {
        return promotionInboxMessage;
    }

    public ArrayList<CTInboxMessage> getRequestInboxMessages() {
        return requestInboxMessage;
    }

    public ArrayList<CTInboxMessage> getRegulatoryInboxMessages() {
        return regulatoryInboxMessage;
    }

    public ArrayList<CTInboxMessage> getOffersInboxMessages() {
        return offersInboxMessage;
    }
}

