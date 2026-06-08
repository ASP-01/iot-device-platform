package com.shiva.iot.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "devices", indexes = {
    @Index(name = "idx_device_serial", columnList = "serial_number", unique = true),
    @Index(name = "idx_device_status", columnList = "status"),
    @Index(name = "idx_device_site",   columnList = "site_id"),
})
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class Device {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "serial_number", unique = true, nullable = false, length = 64)
    private String serialNumber;

    @Column(nullable = false, length = 128)
    private String name;

    @Column(name = "device_type", nullable = false, length = 64)
    private String deviceType;

    @Column(name = "firmware_version", length = 32)
    private String firmwareVersion;

    @Column(name = "site_id", length = 64)
    private String siteId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private DeviceStatus status;

    @Column(name = "last_seen_at")
    private Instant lastSeenAt;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @PrePersist void onCreate() {
        createdAt = updatedAt = Instant.now();
        if (status == null) status = DeviceStatus.OFFLINE;
    }

    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public enum DeviceStatus { ONLINE, OFFLINE, MAINTENANCE, DECOMMISSIONED, ERROR }
}
