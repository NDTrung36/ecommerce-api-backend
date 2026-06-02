package com.ndt.ecommerce.idempotency.util;

import com.ndt.ecommerce.order.dto.request.CheckoutRequest;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class IdempotencyHelper {

    public static String generateRequestHash(Long userId, CheckoutRequest request) {
        String raw = userId + "|" +
                request.getShippingFullName() + "|" +
                request.getShippingPhone() + "|" +
                request.getShippingAddress() + "|" +
                (request.getNote() != null ? request.getNote() : "") + "|" +
                request.getPaymentMethod();

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encodedHash = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(encodedHash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not found", e);
        }
    }

    private static String bytesToHex(byte[] hash) {
        StringBuilder hexString = new StringBuilder(2 * hash.length);
        for (byte b : hash) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) {
                hexString.append('0');
            }
            hexString.append(hex);
        }
        return hexString.toString();
    }
}
