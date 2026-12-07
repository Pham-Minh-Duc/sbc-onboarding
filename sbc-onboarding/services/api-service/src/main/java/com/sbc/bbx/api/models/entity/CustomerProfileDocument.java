package com.sbc.bbx.api.models.entity;
//document Mongo customer_profile (read model)
import com.sbc.bbx.api.constants.AppConstants;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * TODO: Model MongoDB Read Model (customer_profile) or notification audit log document.
 */
@Data
@Document(collection = AppConstants.COLLECTION_CUSTOMER_PROFILE)
public class CustomerProfileDocument {

    @Id
    private String id;
    private String status;
    @Field("personal_info")
    private PersonalInfo personalInfo;
    private List<AccountInfo> accounts = new ArrayList<>();
    private Instant createdAt;
    private Instant updatedAt;
}
