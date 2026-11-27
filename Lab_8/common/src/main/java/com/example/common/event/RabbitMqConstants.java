package com.example.common.event;

public final class RabbitMqConstants {
    public static final String EXCHANGE_NAME = "bookstore.events.exchange";
    public static final String QUEUE_NAME = "bookstore.catalog.events.queue";
    public static final String ROUTING_KEY_PATTERN = "book.*";
    public static final String ROUTING_KEY_CREATED = "book.created";
    public static final String ROUTING_KEY_PRICE_UPDATED = "book.price_updated";
    public static final String ROUTING_KEY_DELETED = "book.deleted";

    private RabbitMqConstants() {
    }
}