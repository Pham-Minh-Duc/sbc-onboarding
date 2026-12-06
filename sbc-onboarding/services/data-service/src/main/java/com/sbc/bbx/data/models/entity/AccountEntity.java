package com.sbc.bbx.data.models.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

@Data
@Table("account")
public class AccountEntity {

    @Id
    private UUID id;

    @Column("customer_id")
    private UUID customerId;

    @Column("account_num")
    private String accountNum;

    private String type;
    private BigDecimal balance;

    @Column("created_at")
    private Instant createdAt;
}