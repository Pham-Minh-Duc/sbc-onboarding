GET /actuator/health:
    Kiểm tra service còn sống
    Actuator, không vào business flow
POST /customers:
    Tạo customer mới
    api-service → NATS → data-service → Postgres + Mongo
POST /customers trùng email/mobile:
    Chặn customer trùng
    Mongo pre-check, không gọi NATS
POST /customers sai format:
    Chặn request không hợp lệ
    Bean Validation tại controller
POST /graphql health:
    Trả hằng số OK
    DGS resolver, không đọc DB
POST /graphql customer(id):
    Đọc customer từ read model
    Mongo customer_profile
POST /graphql customer không tồn tại:
    Trả lỗi CUSTOMER_NOT_FOUND
    Mongo query rỗng → GraphQL error
POST /accounts:	Mở account