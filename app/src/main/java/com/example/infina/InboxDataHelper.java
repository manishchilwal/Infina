package com.example.infina;


import com.clevertap.android.sdk.inbox.CTInboxMessage;
import com.clevertap.android.sdk.inbox.CTInboxMessageContent;

import java.util.List;

/**
 * Helper class that extracts display-relevant fields from a {@link CTInboxMessage}.
 * Centralizes safe access to message content, colors, URLs, and metadata,
 * used by {@link InboxAdapter} to populate each inbox item view.
 */
public class InboxDataHelper {

    private final CTInboxMessage message;

    /**
     * @param message the CleverTap inbox message to wrap
     */
    public InboxDataHelper(CTInboxMessage message) {
        this.message = message;
    }

    /** @return the type string of the message (e.g., "message-icon", "simple") */
    public String getMessageType() {
        return String.valueOf(message.getType());
    }

    /** @return true if the message has already been read */
    public boolean isMessageRead() {
        return message.isRead();
    }

    /** @return the unique message ID used to mark messages as read and fire viewed events */
    public String getMessageId() {
        return message.getMessageId();
    }

    /** @return the hex background color string for the card, or null if not set */
    public String getBackgroundColor() {
        return message.getBgColor();
    }

    /** @return the hex text color for the message body, or null if content is missing */
    public String getMessageColor() {
        List<?> contents = message.getInboxMessageContents();
        if (contents != null && contents.size() > 0 && contents.get(0) instanceof CTInboxMessageContent) {
            return ((CTInboxMessageContent) contents.get(0)).getMessageColor();
        }
        return null;
    }

    /** @return the hex text color for the message title, or null if content is missing */
    public String getTitleColor() {
        List<?> contents = message.getInboxMessageContents();
        if (contents != null && contents.size() > 0 && contents.get(0) instanceof CTInboxMessageContent) {
            return ((CTInboxMessageContent) contents.get(0)).getTitleColor();
        }
        return null;
    }

    /** @return the body/message text of the notification, or null if content is missing */
    public String getMessageText() {
        List<?> contents = message.getInboxMessageContents();
        if (contents != null && contents.size() > 0 && contents.get(0) instanceof CTInboxMessageContent) {
            return ((CTInboxMessageContent) contents.get(0)).getMessage();
        }
        return null;
    }

    /** @return the title text of the notification, or null if content is missing */
    public String getTitleText() {
        List<?> contents = message.getInboxMessageContents();
        if (contents != null && contents.size() > 0 && contents.get(0) instanceof CTInboxMessageContent) {
            return ((CTInboxMessageContent) contents.get(0)).getTitle();
        }
        return null;
    }

    /** @return the media/image URL for the notification card, or null if not present */
    public String getImageUrl() {
        List<?> contents = message.getInboxMessageContents();
        if (contents != null && contents.size() > 0 && contents.get(0) instanceof CTInboxMessageContent) {
            return ((CTInboxMessageContent) contents.get(0)).getMedia();
        }
        return null;
    }

    /** @return the icon URL shown for "message-icon" type messages, or null if not present */
    public String getIconUrl() {
        List<?> contents = message.getInboxMessageContents();
        if (contents != null && contents.size() > 0 && contents.get(0) instanceof CTInboxMessageContent) {
            return ((CTInboxMessageContent) contents.get(0)).getIcon();
        }
        return null;
    }
}
