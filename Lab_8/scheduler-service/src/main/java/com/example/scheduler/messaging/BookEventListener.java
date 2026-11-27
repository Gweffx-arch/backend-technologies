package com.example.scheduler.messaging;

import com.example.common.event.BookDomainEvent;
import com.example.common.event.RabbitMqConstants;
import com.example.scheduler.service.AuditLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BookEventListener {

    private final AuditLogService auditLogService;

    @RabbitListener(queues = RabbitMqConstants.QUEUE_NAME)
    public void onBookEvent(BookDomainEvent event) {
        auditLogService.processEvent(event);
    }
}