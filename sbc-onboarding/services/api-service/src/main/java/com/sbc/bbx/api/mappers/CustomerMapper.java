package com.sbc.bbx.api.mappers;
//MapStruct mapper: chuyển CustomerProfileDocument (entity Mongo) → CustomerResponse (DTO trả client). Lúc compile MapStruct tự sinh class CustomerMapperImpl.
import com.sbc.bbx.api.models.dto.response.CustomerResponse;
import com.sbc.bbx.api.models.entity.CustomerProfileDocument;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * TODO: Define MapStruct mapping methods between entities/documents and DTOs.
 */
@Mapper(componentModel = "spring")
public interface CustomerMapper {
    @Mapping(target = "email", source = "personalInfo.email")
    @Mapping(target = "mobile", source = "personalInfo.mobile")
    @Mapping(target = "fullName", source = "personalInfo.fullName")
    CustomerResponse toResponse(CustomerProfileDocument document);
}
