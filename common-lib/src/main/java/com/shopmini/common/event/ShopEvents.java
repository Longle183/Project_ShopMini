package com.shopmini.common.event;

public final class ShopEvents {

    public static final String EXCHANGE = "shop.events";

    public static final String USER_REGISTERED = "auth.user.registered";
    public static final String ORDER_CREATED = "order.created";
    public static final String ORDER_CANCELLED = "order.cancelled";
    public static final String ORDER_STATUS_CHANGED = "order.status.changed";
    public static final String PAYMENT_COMPLETED = "payment.completed";
    public static final String PAYMENT_FAILED = "payment.failed";

    private ShopEvents() {
    }
}
