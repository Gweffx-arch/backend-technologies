package com.example.catalog.messaging;

import com.example.common.event.BookDomainEvent;
import com.example.common.event.RabbitMqConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class BookEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleAfterCommit(BookDomainEvent event) {
        String routingKey = switch (event.eventType()) {
            case BOOK_CREATED -> RabbitMqConstants.ROUTING_KEY_CREATED;
            case BOOK_PRICE_UPDATED -> RabbitMqConstants.ROUTING_KEY_PRICE_UPDATED;
            case BOOK_DELETED -> RabbitMqConstants.ROUTING_KEY_DELETED;
        };

        rabbitTemplate.convertAndSend(
                RabbitMqConstants.EXCHANGE_NAME,
                routingKey,
                event,
                message -> {
                    message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                    return message;
                }
        );
        log.info("Published event after commit: type={}, eventId={}, bookId={}",
                event.eventType(), event.eventId(), event.bookId());
    }
}