# logger-service

Audit log consumer: reads audit events from Kafka and persists them to PostgreSQL.

## Stack

- Java 21
- Spring Boot 3.5.16
- Kafka (consumer)
- PostgreSQL
- Port 8086

## Responsibilities

- Consumes audit events from the Kafka topic `system-audit-logs`
- Persists them to the PostgreSQL tables `T_AUDIT_LOG` and `T_AUDIT_LOG_DETAIL`

## Run

```powershell
.\mvnw.cmd spring-boot:run
```

Build:

```powershell
.\mvnw.cmd clean package
```

Tests need running Postgres and Kafka instances:

```powershell
.\mvnw.cmd test
```

## Configuration

| Variable | Required |
|---|---|
| `DATABASE_URL` | yes |
| `DATABASE_USERNAME` | yes |
| `DATABASE_PASSWORD` | yes |
| `LAAWE_BOOTSTRAP_KFK_SERVER` | yes |
| `LAAWE_LOGGER_CONSUMER_GROUP` | yes |

## Dependencies

Depends on `purchasing-common` 1.0.0, resolved from the [JitPack](https://jitpack.io) repository.
