package com.sbc.bbx.api.services.impl;
//luồng tạo customer: check trùng Mongo → gọi NATS data-service → lưu read model Mongo → publish CUSTOMER_CREATED
import com.sbc.bbx.api.connectors.DataServiceGateway;
import com.sbc.bbx.api.models.dto.response.CustomerCreatedReply;
import org.springframework.dao.DuplicateKeyException;
import com.sbc.bbx.api.constants.AppConstants;
import com.sbc.bbx.api.exceptions.BusinessException;
import com.sbc.bbx.api.mappers.CustomerMapper;
import com.sbc.bbx.api.models.dto.request.CreateCustomerRequest;
import com.sbc.bbx.api.models.dto.response.CustomerResponse;
import com.sbc.bbx.api.models.entity.CustomerProfileDocument;
import com.sbc.bbx.api.models.entity.PersonalInfo;
import com.sbc.bbx.api.repositories.CustomerProfileRepository;
import com.sbc.bbx.api.services.CustomerService;
import com.sbc.bbx.api.messaging.OnboardingEventPublisher;
import com.sbc.bbx.api.models.dto.event.CustomerCreatedEventData;
import com.sbc.bbx.blueprint.models.ApiErrorDetail;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * TODO: Implement business logic, domain validations, and reactive orchestration here.
 * SBC rules:
 * - Never call .block() inside a reactive pipeline.
 * - Avoid nested flatMap blocks; extract small helper methods and use method references.
 */
@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {

    private final CustomerProfileRepository customerProfileRepository;
    private final CustomerMapper customerMapper;
    private final DataServiceGateway dataServiceGateway;
    private final OnboardingEventPublisher onboardingEventPublisher;

    @Override
    public Mono<CustomerResponse> createCustomer(CreateCustomerRequest request) {
        return assertNotDuplicate(request)
                .then(dataServiceGateway.createCustomer(request))
                .flatMap(reply -> customerProfileRepository.save(buildProfile(request, reply)))
                .map(document -> toResponseAndPublish(document))
                .onErrorMap(DuplicateKeyException.class, ex -> new BusinessException(
                        AppConstants.ERROR_DUPLICATE_CUSTOMER,
                        "Customer already exists",
                        HttpStatus.CONFLICT));
    }

    private Mono<Void> assertNotDuplicate(CreateCustomerRequest request) {
        Mono<Boolean> emailExists =
                customerProfileRepository.existsByPersonalInfoEmail(request.getEmail());
        Mono<Boolean> mobileExists =
                customerProfileRepository.existsByPersonalInfoMobile(request.getMobile());

        return Mono.zip(emailExists, mobileExists)
                .flatMap(tuple -> {
                    List<ApiErrorDetail> details = new ArrayList<>();
                    if (Boolean.TRUE.equals(tuple.getT1())) {
                        details.add(new ApiErrorDetail("email", request.getEmail()));
                    }
                    if (Boolean.TRUE.equals(tuple.getT2())) {
                        details.add(new ApiErrorDetail("mobile", request.getMobile()));
                    }
                    if (details.isEmpty()) {
                        return Mono.<Void>empty();
                    }
                    return Mono.<Void>error(new BusinessException(
                            AppConstants.ERROR_DUPLICATE_CUSTOMER,
                            "Customer already exists",
                            HttpStatus.CONFLICT,
                            details));
                });
    }

    private CustomerResponse toResponseAndPublish(CustomerProfileDocument document) {
        CustomerResponse response = customerMapper.toResponse(document);

        CustomerCreatedEventData data = CustomerCreatedEventData.builder()
                .customerId(document.getId())
                .email(document.getPersonalInfo().getEmail())
                .mobile(document.getPersonalInfo().getMobile())
                .fullName(document.getPersonalInfo().getFullName())
                .status(document.getStatus())
                .build();

        onboardingEventPublisher.publish(
                AppConstants.EVENT_CUSTOMER_CREATED, document.getId(), data);
        return response;
    }

    private CustomerProfileDocument buildProfile(
            CreateCustomerRequest request, CustomerCreatedReply reply) {
        Instant now = Instant.now();

        PersonalInfo personalInfo = new PersonalInfo();
        personalInfo.setFullName(reply.getFullName() != null ? reply.getFullName() : request.getFullName());
        personalInfo.setEmail(reply.getEmail() != null ? reply.getEmail() : request.getEmail());
        personalInfo.setMobile(reply.getMobile() != null ? reply.getMobile() : request.getMobile());

        CustomerProfileDocument document = new CustomerProfileDocument();
        document.setId(reply.getId());
        document.setStatus(AppConstants.CUSTOMER_STATUS_PASSED);
        document.setPersonalInfo(personalInfo);
        document.setCreatedAt(reply.getCreatedAt() != null ? reply.getCreatedAt() : now);
        document.setUpdatedAt(now);
        return document;
    }
}
