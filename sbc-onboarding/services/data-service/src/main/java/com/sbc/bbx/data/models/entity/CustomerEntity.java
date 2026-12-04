package com.sbc.bbx.data.models.entity;

import java.time.Instant;
import java.util.UUID;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Data
@Table("customer")
public class CustomerEntity {

    @Id
    private UUID id;
    private String email;
    private String mobile;
    private String fullName;
    private Instant createdAt;
}