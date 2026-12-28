package com.rewardledger.claim;

import java.security.SecureRandom;

import org.springframework.stereotype.Component;

/** Codes are worth money, so they use SecureRandom: nobody can predict the next one. */
@Component
public class ClaimCodeGenerator {

    /** No 0/O or 1/I, because people read these codes out loud at a till. */
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int LENGTH = 12;

    private final SecureRandom random = new SecureRandom();

    public String next() {
        StringBuilder code = new StringBuilder("RL-");
        for (int i = 0; i < LENGTH; i++) {
            code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return code.toString();
    }
}
