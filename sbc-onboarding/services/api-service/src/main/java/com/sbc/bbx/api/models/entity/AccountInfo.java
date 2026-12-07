package com.sbc.bbx.api.models.entity;
//account nhúng trong document (có @Field("id") để không bị map thành _id)
import lombok.Data;
import org.springframework.data.mongodb.core.mapping.Field;

import java.math.BigDecimal;
import java.time.Instant;

@Data
public class AccountInfo {
    @Field("id")
    private String id;
    private String accountNum;
    private String type;
    private BigDecimal balance;
    private Instant createdAt;
}
