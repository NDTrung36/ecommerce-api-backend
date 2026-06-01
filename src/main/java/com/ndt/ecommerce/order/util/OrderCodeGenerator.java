package com.ndt.ecommerce.order.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;

/**
 * Utility class to generate unique order codes.
 * Format: ORD-yyyyMMdd-HHmmss-XXXX (4-digit random)
 * Example: ORD-20260601-210530-4821
 */
public final class OrderCodeGenerator {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final Random RANDOM = new Random();

    private OrderCodeGenerator() {
        // Utility class, no instantiation
    }

    /**
     * Generate a unique order code.
     *
     * @return order code in format ORD-yyyyMMdd-HHmmss-XXXX
     */
    public static String generate() {
        String timestamp = LocalDateTime.now().format(FORMATTER);
        int randomSuffix = 1000 + RANDOM.nextInt(9000); // 1000-9999
        return "ORD-" + timestamp + "-" + randomSuffix;
    }
}
