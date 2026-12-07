package com.sbc.bbx.api.models.dto.event;
// phần data của từng loại event
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerCreatedEventData {

    private String customerId;
    private String email;
    private String mobile;
    private String fullName;
    private String status;
}