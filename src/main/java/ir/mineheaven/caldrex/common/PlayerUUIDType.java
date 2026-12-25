package ir.mineheaven.caldrex.common;

public enum PlayerUUIDType {
    FIXED,
    REAL,
    OFFLINE;

    public boolean supportsPremiumIds() {
        return this == FIXED || this == REAL;
    }

    public boolean supportsAccountTypeChanges() {
        return this == FIXED || this == OFFLINE;
    }
}
