package com.example.hogwartscorner.security;

import org.mindrot.jbcrypt.BCrypt;

public final class PasswordHasher {
    private static final int LOG_ROUNDS = 12;

    private PasswordHasher() {
    }

    public static String hashPassword(String plainPassword) {
        if (plainPassword == null || plainPassword.isEmpty()) {
            throw new IllegalArgumentException(
                    "Password cannot be empty"
            );
        }

        return BCrypt.hashpw(
                plainPassword,
                BCrypt.gensalt(LOG_ROUNDS)
        );
    }

    public static boolean checkPassword(
            String plainPassword,
            String storedHash
    ) {
        if (plainPassword == null
                || plainPassword.isEmpty()
                || storedHash == null
                || storedHash.isEmpty()) {
            return false;
        }

        try {
            return BCrypt.checkpw(
                    plainPassword,
                    storedHash
            );
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
