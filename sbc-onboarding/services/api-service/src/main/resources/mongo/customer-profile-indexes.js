// script tạo unique index cho customer_profile (email, mobile, accountNum). Chạy thủ công 1 lần vào Mongo.
const db = db.getSiblingDB('onboarding_read_db');

db.customer_profile.createIndex(
    { 'personal_info.email': 1 },
    { name: 'uq_profile_email', unique: true }
);

db.customer_profile.createIndex(
    { 'personal_info.mobile': 1 },
    { name: 'uq_profile_mobile', unique: true }
);

db.customer_profile.createIndex(
    { 'accounts.accountNum': 1 },
    { name: 'uq_profile_account_num', unique: true, sparse: true }
);

printjson(db.customer_profile.getIndexes());