package com.sbc.bbx.data.models.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

/**
 * TODO: Define R2DBC entities mapped to PostgreSQL tables (customer, account, transaction_log).
 */
@Data
@Table("sample_table")
public class SampleEntity {

    @Id
    private String id;
}
