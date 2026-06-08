package com.shiva.iot.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "telemetry", indexes = {
    @Index(name = "idx_telemetry_device_ts", columnList = "device_id, timestamp"),
    @Index(name = "idx_telemetry_ts", columnList = "timestamp"),
})
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class Telemetry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "device_id", nullable = false)
    private UUID deviceId;

    @Column(nullable = false)
    private Instant timestamp;

    @Column(name = "metric_key", nullable = false, length = 64)
    private String metricKey;

    @Column(name = "metric_value", nullable = false)
    private Double metricValue;

    @Column(length = 16)
    private String unit;

    @PrePersist void onCreate() { if (timestamp == null) timestamp = Instant.now(); }
}
