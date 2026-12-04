# Contracts — SBC OJT Onboarding

Tài liệu này là nguồn sự thật cho 3 service. Mọi thay đổi phải cập nhật file này trước.

## 1. REST API — api-service (:8081)

Base URL: `http://localhost:8081`
`Content-Type: application/json`, `Accept: application/json`

### 1.1 POST /customers

Tạo customer mới. Đây là bước 1 của luồng onboarding.

Request:
```json
{
  "email": "a@b.com",
  "mobile": "0901234567",
  "fullName": "Nguyen Van A"
}
```

| Field | Kiểu | Bắt buộc | Ràng buộc |
|---|---|---|---|
| email | string | có | RFC 5322, tối đa 255 ký tự |
| mobile | string | có | `^0\d{9}$` (10 số, bắt đầu bằng 0) |
| fullName | string | có | 1–100 ký tự |

Response `201 Created`:
```json
{
  "id": "3f1c9a2e-8b7d-4c51-9f0a-1d2e3b4c5d6e",
  "email": "a@b.com",
  "mobile": "0901234567",
  "fullName": "Nguyen Van A",
  "status": "PASSED",
  "createdAt": "2026-12-02T10:15:30Z"
}
```
- `id`: UUID v4, **do data-service sinh** và trả về qua NATS reply.
- `status`: IDV mock — api-service set `PASSED` ngay sau khi tạo (xem mục 6).

Response `409 Conflict` — email **hoặc** mobile đã tồn tại:
```json
{
  "code": "DUPLICATE_CUSTOMER",
  "message": "Customer already exists",
  "traceId": "5b2f0c11-...",
  "timestamp": "2026-12-02T10:15:30Z",
  "details": [
    { "field": "email", "value": "a@b.com" }
  ]
}
```
`details` chứa đúng field bị trùng; nếu trùng cả hai thì có 2 phần tử.

### 1.2 POST /accounts

Mở account cho customer đã tồn tại và đã pass IDV.

Request:
```json
{
  "customerId": "3f1c9a2e-8b7d-4c51-9f0a-1d2e3b4c5d6e",
  "accountType": "SAVINGS"
}
```

| Field | Kiểu | Bắt buộc | Ràng buộc |
|---|---|---|---|
| customerId | string (UUID) | có | phải tồn tại trong read model |
| accountType | string enum | có | `SAVINGS` \| `CURRENT` |

Response `201 Created`:
```json
{
  "id": "9a8b7c6d-5e4f-4a3b-9c2d-1e0f9a8b7c6d",
  "customerId": "3f1c9a2e-8b7d-4c51-9f0a-1d2e3b4c5d6e",
  "accountNum": "1000123456",
  "accountType": "SAVINGS",
  "balance": 0.00,
  "createdAt": "2026-12-02T10:20:00Z"
}
```
- `accountNum`: 10 chữ số, **do data-service sinh**, unique.
- `balance`: `numeric(19,2)`, khởi tạo `0.00`.

Response `422 Unprocessable Entity` — 3 lý do, phân biệt bằng `code`:

| code | Khi nào |
|---|---|
| `CUSTOMER_NOT_FOUND` | customerId không có trong read model |
| `IDV_NOT_PASSED` | customer tồn tại nhưng `status != PASSED` |
| `ACCOUNT_ALREADY_EXISTS` | customer đã có account |

```json
{
  "code": "IDV_NOT_PASSED",
  "message": "Customer has not passed identity verification",
  "traceId": "5b2f0c11-...",
  "timestamp": "2026-12-02T10:20:00Z",
  "details": []
}
```

### 1.3 ApiErrorResponse (dùng chung)

| Field | Kiểu | Ghi chú |
|---|---|---|
| code | string | SCREAMING_SNAKE_CASE, xem bảng dưới |
| message | string | mô tả cho client, không chứa stack trace |
| traceId | string | lấy từ `x-request-id`, nếu không có thì tự sinh |
| timestamp | string | ISO-8601 UTC, vd `2026-12-02T10:15:30Z` |
| details | array | `[{field, value}]` hoặc `[]` |

Bảng mã lỗi:

| HTTP | code | Khi nào |
|---|---|---|
| 400 | `VALIDATION_ERROR` | thiếu field / sai format |
| 404 | `RESOURCE_NOT_FOUND` | sai path |
| 409 | `DUPLICATE_CUSTOMER` | email/mobile trùng |
| 422 | `CUSTOMER_NOT_FOUND` | không có customer |
| 422 | `IDV_NOT_PASSED` | chưa pass IDV |
| 422 | `ACCOUNT_ALREADY_EXISTS` | đã có account |
| 502 | `DATA_SERVICE_ERROR` | NATS reply `status=FAILED` |
| 504 | `DATA_SERVICE_TIMEOUT` | NATS request quá 5000 ms |
| 500 | `INTERNAL_ERROR` | lỗi không xác định |

## 2. NATS — command đồng bộ (api-service → data-service)

- URL: `nats://localhost:4222`
- Không auth, không TLS (local)
- Pattern: **request-reply**. api-service gọi `connection.request(subject, payload, timeout)`, data-service trả lời vào `message.getReplyTo()`
- Timeout mặc định: **5000 ms**
- Queue group của data-service: `data-service-workers` (cho phép scale ngang)
- Payload: JSON UTF-8, tối đa 1 MB

Headers chuẩn (dùng ở cả request và reply):

| Header | Bắt buộc | Giá trị | Ghi chú |
|---|---|---|---|
| `x-request-id` | request: có | UUID | api-service sinh, data-service copy lại vào reply |
| `status` | reply: có | `SUCCESS` \| `FAILED` | chỉ dùng trong reply |
| `error-code` | reply: chỉ khi FAILED | vd `DUPLICATE_CUSTOMER` | map 1-1 với `ApiErrorResponse.code` |
| `error-message` | reply: chỉ khi FAILED | string | không chứa stack trace |

### 2.1 Subject: `data.customer.create`

Publisher: api-service · Subscriber: data-service (queue `data-service-workers`)

Request payload:
```json
{
  "email": "a@b.com",
  "mobile": "0901234567",
  "fullName": "Nguyen Van A"
}
```

Reply `SUCCESS` (payload):
```json
{
  "id": "3f1c9a2e-8b7d-4c51-9f0a-1d2e3b4c5d6e",
  "email": "a@b.com",
  "mobile": "0901234567",
  "fullName": "Nguyen Van A",
  "createdAt": "2026-12-02T10:15:30Z"
}
```

Reply `FAILED` — body rỗng, thông tin nằm ở headers:
```
status: FAILED
error-code: DUPLICATE_CUSTOMER
error-message: Customer already exists
x-request-id: 5b2f0c11-...
```

Hai lớp chống trùng:
1. api-service check trước trong MongoDB (nhanh, trả 409 sớm)
2. data-service dựa vào unique index `customer(email)` và `customer(mobile)`; nếu Postgres báo vi phạm → reply `FAILED` + `DUPLICATE_CUSTOMER`

### 2.2 Subject: `data.account.create`

Request payload:
```json
{
  "customerId": "3f1c9a2e-8b7d-4c51-9f0a-1d2e3b4c5d6e",
  "accountType": "SAVINGS"
}
```

Reply `SUCCESS` (payload):
```json
{
  "id": "9a8b7c6d-5e4f-4a3b-9c2d-1e0f9a8b7c6d",
  "customerId": "3f1c9a2e-8b7d-4c51-9f0a-1d2e3b4c5d6e",
  "accountNum": "1000123456",
  "accountType": "SAVINGS",
  "balance": 0.00,
  "createdAt": "2026-12-02T10:20:00Z"
}
```

Reply `FAILED` — `error-code` là một trong `CUSTOMER_NOT_FOUND`, `IDV_NOT_PASSED`, `ACCOUNT_ALREADY_EXISTS`.

Ghi chú: data-service chỉ ghi PostgreSQL. Việc kiểm tra IDV / đã có account làm ở **api-service trên read model** (theo sequence diagram); data-service vẫn kiểm tra lại `customer_id` tồn tại để bảo vệ system of record.

### 2.3 Xử lý lỗi phía api-service

|      Tình huống        | HTTP trả về client |
|------------------------|--------------------|
| reply `status=SUCCESS` |      201           |
| reply `status=FAILED` + `DUPLICATE_CUSTOMER` | 409 |
| reply `status=FAILED` + 3 mã 422 | 422 |
| reply `status=FAILED` + mã khác | 502 `DATA_SERVICE_ERROR` |
| `request()` timeout | 504 `DATA_SERVICE_TIMEOUT` |
| không có subscriber (503 no responders) | 502 `DATA_SERVICE_ERROR` |

## 3. Kafka — event bất đồng bộ

- Broker: `localhost:9092`
- Topic: **`onboarding.events`** (single topic, phân biệt bằng field `type`)
- Partitions: 3 · Replication factor: 1 (local)
- Key: `customerId` → đảm bảo event của cùng 1 customer vào cùng partition, giữ thứ tự
- Value: JSON UTF-8 (envelope bên dưới)
- Producer: api-service · Consumer: notif-service (group `notif-service-group`)
- `auto-offset-reset: earliest`, **`enable-auto-commit: false`**, ack thủ công sau khi ghi Mongo xong

### 3.1 Envelope (dùng chung)

```json
{
  "eventId": "b7e2c1d4-3a5f-4e6b-8c9d-0f1a2b3c4d5e",
  "type": "CUSTOMER_CREATED",
  "occurredAt": "2026-12-02T10:15:30Z",
  "version": 1,
  "data": { }
}
```

| Field | Kiểu | Ghi chú |
|---|---|---|
| eventId | string (UUID) | api-service sinh; dùng để chống xử lý trùng |
| type | string | `CUSTOMER_CREATED` \| `ACCOUNT_OPENED` |
| occurredAt | string ISO-8601 UTC | thời điểm phát event |
| version | int | schema version, hiện tại `1` |
| data | object | payload theo `type` |

### 3.2 `CUSTOMER_CREATED`

```json
{
  "eventId": "b7e2c1d3-...",
  "type": "CUSTOMER_CREATED",
  "occurredAt": "2026-12-02T10:15:30Z",
  "version": 1,
  "data": {
    "customerId": "3f1c9a2e-8b7d-4c51-9f0a-1d2e3b4c5d6e",
    "email": "a@b.com",
    "mobile": "0901234567",
    "fullName": "Nguyen Van A",
    "status": "PASSED"
  }
}
```

### 3.3 `ACCOUNT_OPENED`

```json
{
  "eventId": "c8f3d2e4-...",
  "type": "ACCOUNT_OPENED",
  "occurredAt": "2026-12-02T10:20:00Z",
  "version": 1,
  "data": {
    "accountId": "9a8b7c6d-5e4f-4a3b-9c2d-1e0f9a8b7c6d",
    "customerId": "3f1c9a2e-8b7d-4c51-9f0a-1d2e3b4c5d6e",
    "accountNum": "1000123456",
    "accountType": "SAVINGS",
    "balance": 0.00,
    "email": "a@b.com",
    "fullName": "Nguyen Van A"
  }
}
```
`email` + `fullName` có trong event để notif-service render template **mà không phải gọi lại service khác**.

### 3.4 Quy ước consume

| Điểm | Quy ước |
|---|---|
| Idempotency | unique index `notification_logs.eventId`; trùng → bỏ qua, vẫn commit offset |
| Ack | commit offset **sau** khi ghi Mongo thành công |
| Lỗi render | log ERROR, ghi log với `status=FAILED`, vẫn commit (không retry vô hạn) |
| Event lạ (`type` khác) | log WARN, commit, bỏ qua |
| Deserialize lỗi | `ErrorHandlingDeserializer` bọc `StringDeserializer`, bỏ record lỗi, commit |

## 4. PostgreSQL — system of record (`data-service`)

Database: `onboarding_db` · Schema: `public` · Migration: Liquibase `db/changelog/db.changelog-master.yaml`

### 4.1 `customer`

```sql
CREATE TABLE customer (
    id          UUID PRIMARY KEY,
    email       VARCHAR(255) NOT NULL,
    mobile      VARCHAR(20)  NOT NULL,
    full_name   VARCHAR(100) NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_customer_email  UNIQUE (email),
    CONSTRAINT uq_customer_mobile UNIQUE (mobile)
);
```

### 4.2 `account`

```sql
CREATE TABLE account (
    id           UUID PRIMARY KEY,
    customer_id  UUID NOT NULL REFERENCES customer(id),
    account_num  VARCHAR(20) NOT NULL,
    type         VARCHAR(20) NOT NULL,
    balance      NUMERIC(19,2) NOT NULL DEFAULT 0.00,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_account_num UNIQUE (account_num),
    CONSTRAINT uq_account_customer UNIQUE (customer_id),
    CONSTRAINT ck_account_type CHECK (type IN ('SAVINGS','CURRENT'))
);

CREATE INDEX idx_account_customer ON account (customer_id);
```

`uq_account_customer` chính là thứ đảm bảo rule "1 customer chỉ 1 account" ở tầng DB — nếu api-service check bị race, Postgres vẫn chặn và data-service reply `ACCOUNT_ALREADY_EXISTS`.

### 4.3 `transaction_log`

```sql
CREATE TABLE transaction_log (
    id          UUID PRIMARY KEY,
    account_id  UUID NOT NULL REFERENCES account(id),
    action      VARCHAR(30) NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_transaction_log_account ON transaction_log (account_id);
```
Khi tạo account, data-service insert `action = 'ACCOUNT_OPENED'` trong **cùng transaction** với insert `account`.

### 4.4 Quy ước

| Điểm | Quy ước |
|---|---|
| ID | UUID v4, sinh trong Java (`UUID.randomUUID()`) |
| account_num | 10 chữ số, sinh trong Java, retry nếu vi phạm unique |
| Tiền | `NUMERIC(19,2)`, Java `BigDecimal` |
| Thời gian | `TIMESTAMPTZ`, lưu UTC |
| Đặt tên | DB `snake_case`, JSON `camelCase` |
| Liquibase | Mỗi changeset 1 file YAML, `id` dạng `001-create-customer` |

## 5. MongoDB — read model (`api-service`) + audit log (`notif-service`)

Database đọc: `onboarding_read_db` · Database notif: `notification_db`

### 5.1 `customer_profile` (api-service sở hữu)

```json
{
  "_id": "3f1c9a2e-8b7d-4c51-9f0a-1d2e3b4c5d6e",
  "id": "3f1c9a2e-8b7d-4c51-9f0a-1d2e3b4c5d6e",
  "status": "PASSED",
  "personal_info": {
    "fullName": "Nguyen Van A",
    "email": "a@b.com",
    "mobile": "0901234567"
  },
  "accounts": [
    {
      "id": "9a8b7c6d-5e4f-4a3b-9c2d-1e0f9a8b7c6d",
      "accountNum": "1000123456",
      "type": "SAVINGS",
      "balance": 0.00,
      "createdAt": "2026-12-02T10:20:00Z"
    }
  ],
  "createdAt": "2026-12-02T10:15:30Z",
  "updatedAt": "2026-12-02T10:20:00Z"
}
```

> `_id` = `id` = customerId, để query theo id chỉ cần 1 index mặc định, không cần index phụ.
> `personal_info` giữ snake_case đúng như spec; GraphQL expose thành `personalInfo`.

Index:
```javascript
db.customer_profile.createIndex({ "personal_info.email": 1 },  { unique: true })
db.customer_profile.createIndex({ "personal_info.mobile": 1 }, { unique: true })
db.customer_profile.createIndex({ "accounts.accountNum": 1 },  { unique: true, sparse: true })
```

### 5.2 `notification_logs` (notif-service sở hữu)

```json
{
  "_id": "d9a4e3f5-...",
  "eventId": "b7e2c1d4-3a5f-4e6b-8c9d-0f1a2b3c4d5e",
  "eventType": "CUSTOMER_CREATED",
  "customerId": "3f1c9a2e-8b7d-4c51-9f0a-1d2e3b4c5d6e",
  "template": "WELCOME_EMAIL",
  "recipient": "a@b.com",
  "status": "SENT",
  "sentAt": "2026-12-02T10:15:31Z"
}
```

Template: `WELCOME_EMAIL` (CUSTOMER_CREATED) · `ACCOUNT_OPENED_EMAIL` (ACCOUNT_OPENED)

Index:
```javascript
db.notification_logs.createIndex({ "eventId": 1 }, { unique: true })
db.notification_logs.createIndex({ "customerId": 1, "sentAt": -1 })
```

## 6. GraphQL — đọc read model (`api-service`)

Endpoint: `/graphql` · GraphiQL: `/graphiql` · Chỉ đọc MongoDB, **không** gọi data-service

```graphql
type Query {
  customer(id: ID!): Customer
}

type Customer {
  id: ID!
  status: String!
  personalInfo: PersonalInfo!
  accounts: [Account!]!
  createdAt: String
}

type PersonalInfo {
  fullName: String!
  email: String!
  mobile: String!
}

type Account {
  id: ID!
  accountNum: String!
  type: String!
  balance: Float!
  createdAt: String
}
```

Query mẫu:
```graphql
query {
  customer(id: "3f1c9a2e-8b7d-4c51-9f0a-1d2e3b4c5d6e") {
    id
    status
    personalInfo { fullName email mobile }
    accounts { accountNum type balance }
  }
}
```

### 6.1 Lỗi GraphQL

Không tìm thấy → `data.customer = null`, `errors[0].extensions.code = "CUSTOMER_NOT_FOUND"`:

```json
{
  "data": { "customer": null },
  "errors": [
    {
      "message": "Customer not found",
      "path": ["customer"],
      "extensions": { "code": "CUSTOMER_NOT_FOUND", "traceId": "5b2f0c11-..." }
    }
  ]
}
```

### 6.2 Quy ước

| Điểm | Quy ước |
|---|---|
| Nguồn dữ liệu | chỉ `customer_profile` |
| accounts | embedded array, 1 document = đủ response |
| balance | `Float` cho đơn giản; nếu cần chính xác tuyệt đối thì đổi sang scalar `BigDecimal` (cần extended scalar) |
| N+1 | không có, vì accounts nằm trong cùng document |





reactive -> webclient
 add feature: edit, delete for api-service, data-service