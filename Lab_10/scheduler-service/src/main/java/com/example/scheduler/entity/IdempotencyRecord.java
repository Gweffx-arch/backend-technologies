package com.example.scheduler.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "idempotency_records", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"userId", "idempotencyKey"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IdempotencyRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String userId;

    @Column(nullable = false)
    private String idempotencyKey;

    @Column(nullable = false)
    private int httpStatus;

    @Lob
    @Column(nullable = false)
    private String responseBody;

    @Column(nullable = false)
    private Instant createdAt;
}