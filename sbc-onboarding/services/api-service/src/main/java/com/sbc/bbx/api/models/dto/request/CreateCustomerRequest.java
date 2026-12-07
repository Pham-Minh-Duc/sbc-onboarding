package com.sbc.bbx.api.models.dto.request;
//body POST /customers + validate (email, mobile, fullName)
import com.sbc.bbx.api.constants.AppConstants;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * TODO: Replace or add *Request classes (SBC naming uses *Request, never *RequestDTO).
 * Keep each DTO in its own top-level file (no static inner classes).
 */
@Data
public class CreateCustomerRequest {

    @NotBlank(message = "email must not be blank")
    @Email(message = "email must be a valid address")
    @Size(max = 255, message = "email must be at most 255 character")
    private String email;

    @NotBlank(message = "mobile must not be blank")
    @Pattern(regexp = AppConstants.MOBILE_REGEX, message = "mobile must be 10 digits and start with 0")
    private String mobile;

    @NotBlank(message = "fullName must not be blank")
    @Size(max = 100, message = "fullName must be between 1 and 100 characters")
    private String fullName;
}
