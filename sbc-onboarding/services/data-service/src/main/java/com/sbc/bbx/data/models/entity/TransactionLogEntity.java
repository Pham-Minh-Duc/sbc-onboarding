package com.sbc.bbx.data.models.entity;

import java.time.Instant;
import java.util.UUID;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

@Data
@Table("transaction_log")
public class TransactionLogEntity {

    @Id
    private UUID id;

    @Column("account_id")
    private UUID accountId;

    private String action;

    @Column("created_at")
    private Instant createdAt;
}