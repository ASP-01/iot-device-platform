package com.shiva.iot.service;

import com.shiva.iot.entity.Device;
import com.shiva.iot.entity.Device.DeviceStatus;
import com.shiva.iot.entity.Telemetry;
import com.shiva.iot.messaging.DeviceCommandPublisher;
import com.shiva.iot.repository.DeviceRepository;
import com.shiva.iot.repository.TelemetryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class DeviceService {

    private final DeviceRepository deviceRepository;
    private final TelemetryRepository telemetryRepository;
    private final DeviceCommandPublisher commandPublisher;

    @Transactional
    public Device register(Device device) {
        deviceRepository.findBySerialNumber(device.getSerialNumber()).ifPresent(existing -> {
            throw new IllegalArgumentException("Device already registered: " + device.getSerialNumber());
        });
        Device saved = deviceRepository.save(device);
        log.info("[IoT] Device registered: serial={} type={}", saved.getSerialNumber(), saved.getDeviceType());
        return saved;
    }

    @Transactional
    public Device updateStatus(UUID deviceId, DeviceStatus newStatus) {
        Device device = findById(deviceId);
        DeviceStatus prev = device.getStatus();
        device.setStatus(newStatus);
        if (newStatus == DeviceStatus.ONLINE) device.setLastSeenAt(Instant.now());
        deviceRepository.save(device);
        log.info("[IoT] Device {} status: {} → {}", deviceId, prev, newStatus);
        return device;
    }

    @Transactional
    public void ingestTelemetry(UUID deviceId, List<Telemetry> readings) {
        readings.forEach(r -> r.setDeviceId(deviceId));
        telemetryRepository.saveAll(readings);
        // Update last-seen
        deviceRepository.findById(deviceId).ifPresent(d -> {
            d.setLastSeenAt(Instant.now());
            if (d.getStatus() == DeviceStatus.OFFLINE) d.setStatus(DeviceStatus.ONLINE);
            deviceRepository.save(d);
        });
        log.debug("[IoT] Telemetry ingested: deviceId={} readings={}", deviceId, readings.size());
    }

    /**
     * Send a command to a device via RabbitMQ fanout.
     * Uses offline-first retry logic: commands queued even if device is temporarily unreachable.
     */
    @Transactional
    public void sendCommand(UUID deviceId, String command, String payload) {
        Device device = findById(deviceId);
        if (device.getStatus() == DeviceStatus.DECOMMISSIONED) {
            throw new IllegalStateException("Cannot send command to decommissioned device: " + deviceId);
        }
        commandPublisher.publish(deviceId, command, payload);
        log.info("[IoT] Command dispatched: deviceId={} command={}", deviceId, command);
    }

    /**
     * Broadcast a command to ALL devices on a site (fanout topology).
     */
    public void broadcastToSite(String siteId, String command, String payload) {
        List<Device> devices = deviceRepository.findBySiteId(siteId);
        log.info("[IoT] Site broadcast: siteId={} command={} targetDevices={}", siteId, command, devices.size());
        devices.stream()
            .filter(d -> d.getStatus() == DeviceStatus.ONLINE || d.getStatus() == DeviceStatus.OFFLINE)
            .forEach(d -> commandPublisher.publish(d.getId(), command, payload));
    }

    @Transactional(readOnly = true)
    public Device findById(UUID id) {
        return deviceRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Device not found: " + id));
    }

    @Transactional(readOnly = true)
    public Page<Device> findAll(Pageable pageable) {
        return deviceRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public List<Telemetry> getLatestTelemetry(UUID deviceId, int limit) {
        return telemetryRepository.findTopByDeviceIdOrderByTimestampDesc(deviceId, Pageable.ofSize(limit));
    }
}
