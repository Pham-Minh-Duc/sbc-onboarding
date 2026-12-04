const db = db.getSiblingDB('notification_db');

db.notification_logs.createIndex(
    { eventId: 1 },
    { name: 'uq_notification_event_id', unique: true }
);

db.notification_logs.createIndex(
    { customerId: 1, sentAt: -1 },
    { name: 'idx_notification_customer_sent_at' }
);

printjson(db.notification_logs.getIndexes());