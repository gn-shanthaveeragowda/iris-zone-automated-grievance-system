package com.iriszone.exception;

/**
 * Application-level failure shown to the user. The plain-message constructor is unchanged;
 * the keyed constructor additionally carries a message-bundle key (and arguments) so the
 * error page can show the text in the visitor's language. The English message stays as the
 * default/fallback and is what gets logged.
 */
public class AppException extends RuntimeException {
    private final String messageKey;
    private final transient Object[] messageArgs;

    public AppException(String message) {
        super(message);
        this.messageKey = null;
        this.messageArgs = new Object[0];
    }

    public AppException(String messageKey, String defaultMessage, Object... messageArgs) {
        super(defaultMessage);
        this.messageKey = messageKey;
        this.messageArgs = messageArgs == null ? new Object[0] : messageArgs;
    }

    public String getMessageKey() {
        return messageKey;
    }

    public Object[] getMessageArgs() {
        return messageArgs;
    }
}
