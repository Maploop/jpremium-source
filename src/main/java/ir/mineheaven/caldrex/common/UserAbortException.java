package ir.mineheaven.caldrex.common;

public class UserAbortException extends Exception {
    private final String messageKey;
    private final String messageNickname;
    private final Boolean abortFlag;

    public UserAbortException(String messageKey) {
        this(messageKey, "", false);
    }

    public UserAbortException(String messageKey, String messageNickname) {
        this(messageKey, messageNickname, false);
    }

    public UserAbortException(String messageKey, Boolean abortFlag) {
        this(messageKey, "", abortFlag);
    }

    public UserAbortException(String messageKey, String messageNickname, Boolean abortFlag) {
        this.messageKey = messageKey;
        this.messageNickname = messageNickname;
        this.abortFlag = abortFlag;
    }

    public String getMessageKey() {
        return this.messageKey;
    }

    public String getMessageNickname() {
        return this.messageNickname;
    }

    public Boolean getAbortFlag() {
        return this.abortFlag;
    }
}
