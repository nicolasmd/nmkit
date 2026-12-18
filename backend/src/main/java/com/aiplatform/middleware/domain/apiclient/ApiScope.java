package com.aiplatform.middleware.domain.apiclient;

public enum ApiScope {

    ORDERS_READ("orders:read"),
    ORDERS_CANCEL("orders:cancel"),
    SHIPMENTS_READ("shipments:read"),
    REFUNDS_READ("refunds:read"),
    REFUNDS_CREATE("refunds:create"),
    PRODUCTS_READ("products:read"),
    CUSTOMERS_READ("customers:read"),
    COUPONS_CREATE("coupons:create"),
    TICKETS_CREATE("tickets:create");

    private final String value;

    ApiScope(String value) {
        this.value = value;
    }

    public String getValue() {
        return this.value;
    }
}
