# SBC OJT — Onboarding Microservices

## Kiến trúc

| Service | Port | Vai trò |
|---|---|---|
| api-service | 8081 | REST entrypoint + GraphQL read model |
| data-service | 8082 | NATS consumer, ghi PostgreSQL |
| notif-service | 8083 | Kafka consumer, ghi notification_logs |

| Infra | Port |
|---|---|
| PostgreSQL | 5432 |
| MongoDB | 27017 |
| Redis | 6379 |
| NATS | 4222 / 8222 (monitor) |
| Kafka | 9092 |

```
Client → api-service ──NATS──→ data-service ──→ PostgreSQL
                     │
                     └──Kafka──→ notif-service
GraphQL ← MongoDB (read model)
```

## Yêu cầu

- JDK 17 (Temurin)
- Maven 3.9+
- Docker Engine + Compose plugin **trong WSL2 Ubuntu** (không dùng Docker Desktop)

Kiểm tra: `docker version` và `docker compose version` phải chạy **trong Ubuntu**, không phải PowerShell.

## Chạy infra

```bash
wsl -d Ubuntu-24.04
cd /mnt/d/MinhDuc/project
docker compose up -d --wait
docker compose ps
```

Kỳ vọng: 5/5 `(healthy)`.

## Chạy service

Mở 3 terminal PowerShell riêng, theo thứ tự:

```powershell
mvn -f services/data-service/pom.xml spring-boot:run
mvn -f services/notif-service/pom.xml spring-boot:run
mvn -f services/api-service/pom.xml spring-boot:run
```

## Test nhanh

```powershell
curl.exe -i -X POST http://localhost:8081/customers `
  -H 'Content-Type: application/json' `
  -d '{"email":"a@b.com","mobile":"0901234567","fullName":"Nguyen Van A"}'

curl.exe -i -X POST http://localhost:8081/accounts `
  -H 'Content-Type: application/json' `
  -d '{"customerId":"<id>","accountType":"SAVINGS"}'
```

GraphQL: mở http://localhost:8081/graphiql

Hợp đồng chi tiết: [docs/contracts.md](docs/contracts.md)

## Lệnh hữu ích

Chạy trong Ubuntu:

```bash
docker compose logs -f kafka
docker compose restart postgres
docker compose down        # giữ data
docker compose down -v     # XOÁ data, dùng khi cần reset sạch
```

## Troubleshooting

- `(unhealthy)` → `docker inspect --format '{{range .State.Health.Log}}{{.ExitCode}} {{.Output}}{{end}}' sbc-ojt-kafka`
- Port bị chiếm → `Get-NetTCPConnection -State Listen | ? LocalPort -in 5432,27017,6379,4222,9092`
- `wsl --shutdown` làm container dừng → mở lại `wsl -d Ubuntu-24.04`