# Unified IoT Device Management Platform

> Full-stack platform for managing industrial IoT device fleets. Spring Boot API gateway with JWT auth, **RabbitMQ topic-exchange command dispatch** with offline-first retry logic, real-time telemetry ingestion, and a React dashboard for live monitoring.

![Java](https://img.shields.io/badge/Java-17-orange) ![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.2-green) ![RabbitMQ](https://img.shields.io/badge/RabbitMQ-3.13-FF6600) ![React](https://img.shields.io/badge/React-18-blue)

## Architecture

```
React Dashboard
      │  REST + JWT
      ▼
Spring Boot API Gateway
  ├── DeviceController   → CRUD, telemetry ingest, command dispatch
  ├── DeviceService      → business logic, optimistic locking
  └── DeviceCommandPublisher
            │  topic exchange: device.<id>.command.<cmd>
            ▼
        RabbitMQ
          ├── Queue: device-001  (per-device, durable)
          ├── Queue: device-002
          └── ...         ← offline-first: messages persist until device reconnects
            │
            ▼
        Edge Devices (500+)
```

## Key Features

| Feature | Detail |
|---|---|
| **Offline-first commands** | RabbitMQ durable queues — commands queue even when device is offline |
| **Topic routing** | `device.<id>.command.<cmd>` routing key per device/command pair |
| **Site broadcast** | Fanout to all devices on a site with one API call |
| **JWT auth** | Spring Security with stateless JWT — all endpoints protected |
| **Telemetry API** | Bulk ingest + latest-N query per device |
| **React dashboard** | Live device status, telemetry viewer, command panel |

## Quick Start

```bash
docker-compose up -d
```

- API: `http://localhost:8080`
- React Dashboard: `http://localhost:3000`
- RabbitMQ Management: `http://localhost:15672` (guest/guest)

## API Examples

```bash
# Register device
curl -X POST http://localhost:8080/api/v1/devices \
  -H "Content-Type: application/json" \
  -d '{"serialNumber":"SN-001","name":"Sensor A1","deviceType":"Temperature Sensor","siteId":"SITE-CHI"}'

# Send command
curl -X POST http://localhost:8080/api/v1/devices/{id}/commands \
  -d '{"command":"RESTART","payload":""}'

# Site broadcast
curl -X POST http://localhost:8080/api/v1/devices/sites/SITE-CHI/broadcast \
  -d '{"command":"UPDATE_FIRMWARE","payload":"v3.2.0"}'

# Ingest telemetry
curl -X POST http://localhost:8080/api/v1/devices/{id}/telemetry \
  -d '[{"metricKey":"temperature","metricValue":23.4,"unit":"C"}]'
```

## Built By

**Shiva Prasad Asigalla** — [github.com/ASP-01](https://github.com/ASP-01)
