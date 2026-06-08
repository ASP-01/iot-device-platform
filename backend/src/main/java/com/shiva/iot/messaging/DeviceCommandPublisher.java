package com.shiva.iot.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class DeviceCommandPublisher {

    private final RabbitTemplate rabbitTemplate;

    @Value("${rabbitmq.exchange.device-commands}") private String commandExchange;
    @Value("${rabbitmq.exchange.telemetry}")        private String telemetryExchange;

    /**
     * Publish a device command using topic routing key: device.<deviceId>.command.<command>
     * RabbitMQ fanout topology ensures delivery even when device is temporarily offline
     * (messages queue in the device-specific queue until consumed).
     */
    public void publish(UUID deviceId, String command, String payload) {
        String routingKey = String.format("device.%s.command.%s", deviceId, command);

        Map<String, Object> message = Map.of(
            "deviceId",  deviceId.toString(),
            "command",   command,
            "payload",   payload != null ? payload : "",
            "timestamp", Instant.now().toEpochMilli(),
            "messageId", UUID.randomUUID().toString()
        );

        rabbitTemplate.convertAndSend(commandExchange, routingKey, message);
        log.debug("[AMQP] Published command: routingKey={} deviceId={}", routingKey, deviceId);
    }

    /**
     * Publish a telemetry event for downstream consumers (analytics, alerting).
     */
    public void publishTelemetryEvent(UUID deviceId, String metricKey, Double value) {
        String routingKey = String.format("device.%s.telemetry.%s", deviceId, metricKey);

        Map<String, Object> message = Map.of(
            "deviceId",  deviceId.toString(),
            "metricKey", metricKey,
            "value",     value,
            "timestamp", Instant.now().toEpochMilli()
        );

        rabbitTemplate.convertAndSend(telemetryExchange, routingKey, message);
    }
}
