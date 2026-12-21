package com.greenloop.domain;

public final class DomainConstants {
    private DomainConstants() {}

    public static final class Role {
        public static final String USER = "USER";
        public static final String RECYCLER = "RECYCLER";
        public static final String ADMIN = "ADMIN";
        private Role() {}
    }

    public static final class OrderStatus {
        public static final String PENDING = "PENDING_DISPATCH";
        public static final String ACCEPTED = "ACCEPTED";
        public static final String IN_PROGRESS = "IN_PROGRESS";
        public static final String COMPLETED = "COMPLETED";
        public static final String CANCELLED = "CANCELLED";
        public static final String CLOSED = "CLOSED_TIMEOUT";
        private OrderStatus() {}
    }
}
