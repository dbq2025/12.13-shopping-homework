package com.campus.mall.support;

import java.util.List;

public final class Support {
    public static final String FAQ_PATH = "/api/support/faq";
    public enum Intent { FAQ, CLARIFY, ORDER_REQUIRED, GUIDE, UNSUPPORTED }
    public enum Action { LOGIN, CART, ORDERS, GUIDE }
    public record Request(String message, String topicId) {}
    public record Evidence(String id, String title) {}
    public record Reply(String answer, Intent intent, String topicId, List<Evidence> evidence,
                        List<String> suggestions, Action action, String mode) {}
}
