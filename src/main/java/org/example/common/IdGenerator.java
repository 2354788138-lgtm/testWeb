package org.example.common;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

public final class IdGenerator {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private IdGenerator() {
    }

    public static String orderNo() {
        return "ORD" + LocalDateTime.now().format(FORMATTER) + randomDigits();
    }

    public static String paymentNo() {
        return "PAY" + LocalDateTime.now().format(FORMATTER) + randomDigits();
    }

    public static String refundNo() {
        return "REF" + LocalDateTime.now().format(FORMATTER) + randomDigits();
    }

    private static String randomDigits() {
        return String.valueOf(ThreadLocalRandom.current().nextInt(1000, 9999));
    }
}
