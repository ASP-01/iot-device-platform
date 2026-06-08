package com.shiva.iot.controller;

import com.shiva.iot.entity.Device;
import com.shiva.iot.entity.Telemetry;
import com.shiva.iot.service.DeviceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/devices")
@RequiredArgsConstructor
public class DeviceController {

    private final DeviceService deviceService;

    @PostMapping
    public ResponseEntity<Device> register(@Valid @RequestBody Device device) {
        return ResponseEntity.status(HttpStatus.CREATED).body(deviceService.register(device));
    }

    @GetMapping
    public Page<Device> list(@PageableDefault(size = 50) Pageable pageable) {
        return deviceService.findAll(pageable);
    }

    @GetMapping("/{id}")
    public Device get(@PathVariable UUID id) { return deviceService.findById(id); }

    @PatchMapping("/{id}/status")
    public Device updateStatus(@PathVariable UUID id, @RequestBody Map<String, String> body) {
        return deviceService.updateStatus(id, Device.DeviceStatus.valueOf(body.get("status")));
    }

    @PostMapping("/{id}/telemetry")
    public ResponseEntity<Void> ingestTelemetry(
            @PathVariable UUID id,
            @RequestBody List<Telemetry> readings) {
        deviceService.ingestTelemetry(id, readings);
        return ResponseEntity.accepted().build();
    }

    @GetMapping("/{id}/telemetry")
    public List<Telemetry> getTelemetry(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "100") int limit) {
        return deviceService.getLatestTelemetry(id, limit);
    }

    @PostMapping("/{id}/commands")
    public ResponseEntity<Void> sendCommand(
            @PathVariable UUID id,
            @RequestBody Map<String, String> body) {
        deviceService.sendCommand(id, body.get("command"), body.get("payload"));
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/sites/{siteId}/broadcast")
    public ResponseEntity<Void> broadcast(
            @PathVariable String siteId,
            @RequestBody Map<String, String> body) {
        deviceService.broadcastToSite(siteId, body.get("command"), body.get("payload"));
        return ResponseEntity.accepted().build();
    }
}
