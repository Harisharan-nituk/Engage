package com.engage.auth.service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Locale;

public final class Totp {

    private static final char[] BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();

    private Totp() {
    }

    public static String newSecret() {
        byte[] bytes = new byte[20];
        RANDOM.nextBytes(bytes);
        return encode(bytes);
    }

    public static boolean verify(String secret, String code) {
        if (secret == null || code == null || !code.matches("\\d{6}")) {
            return false;
        }
        long timestep = Instant.now().getEpochSecond() / 30;
        for (long offset = -1; offset <= 1; offset++) {
            if (code.equals(generate(secret, timestep + offset))) {
                return true;
            }
        }
        return false;
    }

    public static String currentCode(String secret) {
        return generate(secret, Instant.now().getEpochSecond() / 30);
    }

    private static String generate(String secret, long timestep) {
        try {
            byte[] key = decode(secret);
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(ByteBuffer.allocate(8).putLong(timestep).array());
            int offset = hash[hash.length - 1] & 0x0f;
            int binary = ((hash[offset] & 0x7f) << 24)
                    | ((hash[offset + 1] & 0xff) << 16)
                    | ((hash[offset + 2] & 0xff) << 8)
                    | (hash[offset + 3] & 0xff);
            return String.format(Locale.ROOT, "%06d", binary % 1_000_000);
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to compute authenticator code", ex);
        }
    }

    private static String encode(byte[] data) {
        StringBuilder builder = new StringBuilder();
        int buffer = 0;
        int bits = 0;
        for (byte value : data) {
            buffer = (buffer << 8) | (value & 0xff);
            bits += 8;
            while (bits >= 5) {
                builder.append(BASE32[(buffer >> (bits - 5)) & 31]);
                bits -= 5;
            }
        }
        if (bits > 0) {
            builder.append(BASE32[(buffer << (5 - bits)) & 31]);
        }
        return builder.toString();
    }

    private static byte[] decode(String secret) {
        String normalized = secret.trim().toUpperCase(Locale.ROOT).replace("=", "");
        int buffer = 0;
        int bits = 0;
        java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream();
        for (int i = 0; i < normalized.length(); i++) {
            int value = indexOf(normalized.charAt(i));
            buffer = (buffer << 5) | value;
            bits += 5;
            if (bits >= 8) {
                output.write((buffer >> (bits - 8)) & 0xff);
                bits -= 8;
            }
        }
        return output.toByteArray();
    }

    private static int indexOf(char value) {
        for (int i = 0; i < BASE32.length; i++) {
            if (BASE32[i] == value) {
                return i;
            }
        }
        throw new IllegalArgumentException("Invalid authenticator secret");
    }
}
