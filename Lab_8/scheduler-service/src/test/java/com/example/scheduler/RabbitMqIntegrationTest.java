package com.example.scheduler;

import com.example.common.event.BookDomainEvent;
import com.example.common.event.BookEventType;
import com.example.common.event.RabbitMqConstants;
import com.example.scheduler.controller.AuditController;
import org.apache.qpid.server.SystemLauncher;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.listener.RabbitListenerEndpointRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.math.BigDecimal;
import java.net.ServerSocket;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class RabbitMqIntegrationTest {

    private static SystemLauncher brokerLauncher;
    private static int amqpPort;

    @BeforeAll
    static void startEmbeddedAmqpBroker() throws Exception {
        try (ServerSocket socket = new ServerSocket(0)) {
            amqpPort = socket.getLocalPort();
        }
        System.setProperty("qpid.amqp_port", String.valueOf(amqpPort));
        String configUrl = Objects.requireNonNull(
                RabbitMqIntegrationTest.class.getClassLoader().getResource("qpid-config.json")
        ).toExternalForm();

        brokerLauncher = new SystemLauncher();
        brokerLauncher.startup(Map.of(
                "type", "Memory",
                "initialConfigurationLocation", configUrl,
                "startupLoggedToSystemOut", false
        ));
    }

    @AfterAll
    static void stopEmbeddedAmqpBroker() {
        if (brokerLauncher != null) {
            brokerLauncher.shutdown();
        }
    }

    @DynamicPropertySource
    static void registerBrokerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.rabbitmq.host", () -> "localhost");
        registry.add("spring.rabbitmq.port", () -> amqpPort);
        registry.add("spring.rabbitmq.username", () -> "guest");
        registry.add("spring.rabbitmq.password", () -> "guest");
    }

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private RabbitListenerEndpointRegistry listenerRegistry;

    @Autowired
    private AuditController auditController;

    @Test
    @Order(1)
    void scenario1_singleEventPublishedToBroker_isConsumedAndVisibleInAuditEndpoint() throws Exception {
        BookDomainEvent event = new BookDomainEvent(
                UUID.randomUUID().toString(),
                BookEventType.BOOK_CREATED,
                101L,
                "Domain-Driven Design",
                "Eric Evans",
                new BigDecimal("600.00"),
                Instant.now()
        );

        rabbitTemplate.convertAndSend(
                RabbitMqConstants.EXCHANGE_NAME,
                RabbitMqConstants.ROUTING_KEY_CREATED,
                event,
                msg -> {
                    msg.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                    return msg;
                }
        );

        waitForProcessedCount(1);

        Map<String, Object> summary = auditController.getSummary();
        assertEquals(1, summary.get("processedEventsCount"));
        assertEquals(1, summary.get("activeBooksCount"));
        assertEquals(new BigDecimal("600.00"), summary.get("totalCatalogValue"));
    }

    @Test
    @Order(2)
    void scenario4_whenConsumerStopped_twoEventsAreQueuedAndProcessedAfterRestart() throws Exception {
        listenerRegistry.stop();

        BookDomainEvent priceUpdate = new BookDomainEvent(
                UUID.randomUUID().toString(),
                BookEventType.BOOK_PRICE_UPDATED,
                101L,
                "Domain-Driven Design",
                "Eric Evans",
                new BigDecimal("750.00"),
                Instant.now()
        );
        BookDomainEvent secondBook = new BookDomainEvent(
                UUID.randomUUID().toString(),
                BookEventType.BOOK_CREATED,
                102L,
                "Effective Java",
                "Joshua Bloch",
                new BigDecimal("550.00"),
                Instant.now()
        );

        rabbitTemplate.convertAndSend(RabbitMqConstants.EXCHANGE_NAME, RabbitMqConstants.ROUTING_KEY_PRICE_UPDATED, priceUpdate);
        rabbitTemplate.convertAndSend(RabbitMqConstants.EXCHANGE_NAME, RabbitMqConstants.ROUTING_KEY_CREATED, secondBook);

        Thread.sleep(500);
        assertEquals(1, auditController.getSummary().get("processedEventsCount"));

        listenerRegistry.start();
        waitForProcessedCount(3);

        Map<String, Object> summary = auditController.getSummary();
        assertEquals(3, summary.get("processedEventsCount"));
        assertEquals(2, summary.get("activeBooksCount"));
        assertEquals(new BigDecimal("1300.00"), summary.get("totalCatalogValue"));
    }

    private void waitForProcessedCount(int expectedCount) throws InterruptedException {
        for (int i = 0; i < 40; i++) {
            int current = (int) auditController.getSummary().get("processedEventsCount");
            if (current >= expectedCount) {
                return;
            }
            Thread.sleep(100);
        }
        assertTrue((int) auditController.getSummary().get("processedEventsCount") >= expectedCount);
    }
}