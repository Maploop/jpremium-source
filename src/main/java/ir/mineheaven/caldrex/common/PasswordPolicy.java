package ir.mineheaven.caldrex.common;

import java.util.Set;

/** Platform-independent password rules shared by the velocity and bungee commands. */
public final class PasswordPolicy {
    /** The first rule a candidate password breaks; the checks run in this order. */
    public enum Violation {
        UNSAFE_PATTERN,
        CONTAINS_NICKNAME,
        BLOCKED
    }

    private PasswordPolicy() {
    }

    /**
     * Checks the password against the safe pattern, the nickname and the blocked list.
     *
     * @return the first violated rule, or {@code null} when the password is acceptable
     */
    public static Violation validate(String password, String safePasswordPattern, String nickname, Set<String> blockedPasswords) {
        if (!password.matches(safePasswordPattern)) {
            return Violation.UNSAFE_PATTERN;
        } else if (nickname != null && !nickname.isEmpty() && password.toLowerCase().contains(nickname.toLowerCase())) {
            return Violation.CONTAINS_NICKNAME;
        } else if (blockedPasswords.contains(password.toLowerCase())) {
            return Violation.BLOCKED;
        } else {
            return null;
        }
    }

    /** With confirmation enabled the repeated password follows the new one in the arguments. */
    public static boolean confirmationMatches(String[] arguments, int passwordIndex, boolean confirmPassword) {
        return arguments[passwordIndex].equals(arguments[confirmPassword ? passwordIndex + 1 : passwordIndex]);
    }
}
