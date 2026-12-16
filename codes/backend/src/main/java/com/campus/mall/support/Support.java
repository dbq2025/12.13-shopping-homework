package com.campus.mall.support;

import java.util.List;

public final class Support {
    public static final String FAQ_PATH = "/api/support/faq";
    public enum Intent { FAQ, CLARIFY, ORDER_REQUIRED, GUIDE, UNSUPPORTED, ORDER_STATUS, ORDER_AMOUNT, ORDER_TIME, ORDER_ACTION }
    public enum Action { LOGIN, CART, ORDERS, GUIDE }
    public record Event(String type, String time) {}
    public record Facts(String id, com.campus.mall.order.Orders.State status, String amount, List<Event> events) {}
    public record OrderReply(String answer, Intent intent, String topicId, List<Evidence> evidence,
                             List<String> suggestions, String action, String mode, Facts order) {}
    public record Request(String message, String topicId) {}
    public record Evidence(String id, String title) {}
    public record Reply(String answer, Intent intent, String topicId, List<Evidence> evidence,
                        List<String> suggestions, Action action, String mode) {}
}
