package com.dbbackup.notify;

/**
 * Interface for sending backup notifications.
 */
public interface NotificationService {

    /**
     * Sends a notification with the given subject and message body.
     *
     * @param subject the notification subject/title
     * @param message the notification message body
     * @param success whether the operation was successful
     * @throws Exception if sending fails
     */
    void send(String subject, String message, boolean success) throws Exception;

    /**
     * Returns the name of this notification channel.
     *
     * @return channel name (e.g., "Slack")
     */
    String getChannelName();

    /**
     * Checks if this notification service is properly configured.
     *
     * @return true if configured and ready to send
     */
    boolean isConfigured();
}
