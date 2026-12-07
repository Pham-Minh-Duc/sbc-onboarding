package com.sbc.bbx.api.services.impl;
//luồng mở account: đọc read model → validate (PASSED, chưa có account) → NATS tạo account → cập nhật accounts[] trong Mongo → publish ACCOUNT_OPENED.
import com.sbc.bbx.api.connectors.DataServiceGateway;
import com.sbc.bbx.api.constants.AppConstants;
import com.sbc.bbx.api.exceptions.BusinessException;
import com.sbc.bbx.api.messaging.OnboardingEventPublisher;
import com.sbc.bbx.api.models.dto.event.AccountOpenedEventData;
import com.sbc.bbx.api.models.dto.request.CreateAccountRequest;
import com.sbc.bbx.api.models.dto.response.AccountCreatedReply;
import com.sbc.bbx.api.models.dto.response.AccountResponse;
import com.sbc.bbx.api.models.entity.AccountInfo;
import com.sbc.bbx.api.models.entity.CustomerProfileDocument;
import com.sbc.bbx.api.repositories.CustomerProfileRepository;
import com.sbc.bbx.api.services.AccountService;
import java.time.Instant;
import java.util.ArrayList;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {

    private final CustomerProfileRepository customerProfileRepository;
    private final DataServiceGateway dataServiceGateway;
    private final OnboardingEventPublisher onboardingEventPublisher;

    @Override
    public Mono<AccountResponse> createAccount(CreateAccountRequest request) {
        return customerProfileRepository.findById(request.getCustomerId())
                .switchIfEmpty(Mono.error(new BusinessException(
                        AppConstants.ERROR_CUSTOMER_NOT_FOUND,
                        "Customer not found",
                        HttpStatus.UNPROCESSABLE_ENTITY)))
                .flatMap(doc -> validateCanOpenAccount(doc, request))
                .flatMap(doc -> dataServiceGateway.createAccount(request)
                        .flatMap(reply -> saveToReadModel(doc, reply)))
                .map(this::toResponseAndPublish);
    }

    private Mono<CustomerProfileDocument> validateCanOpenAccount(
            CustomerProfileDocument doc, CreateAccountRequest request) {
        if (!AppConstants.CUSTOMER_STATUS_PASSED.equals(doc.getStatus())) {
            return Mono.error(new BusinessException(
                    AppConstants.ERROR_IDV_NOT_PASSED,
                    "Customer has not passed identity verification",
                    HttpStatus.UNPROCESSABLE_ENTITY));
        }
        if (doc.getAccounts() != null && !doc.getAccounts().isEmpty()) {
            return Mono.error(new BusinessException(
                    AppConstants.ERROR_ACCOUNT_ALREADY_EXISTS,
                    "Customer already has an account",
                    HttpStatus.UNPROCESSABLE_ENTITY));
        }
        return Mono.just(doc);
    }

    private Mono<AccountContext> saveToReadModel(
            CustomerProfileDocument doc, AccountCreatedReply reply) {
        AccountInfo info = new AccountInfo();
        info.setId(reply.getId());
        info.setAccountNum(reply.getAccountNum());
        info.setType(reply.getAccountType());
        info.setBalance(reply.getBalance());
        info.setCreatedAt(reply.getCreatedAt());

        if (doc.getAccounts() == null) {
            doc.setAccounts(new ArrayList<>());
        }
        doc.getAccounts().add(info);
        doc.setUpdatedAt(Instant.now());

        return customerProfileRepository.save(doc)
                .thenReturn(new AccountContext(doc, reply));
    }

    private AccountResponse toResponseAndPublish(AccountContext context) {
        AccountCreatedReply reply = context.reply();
        CustomerProfileDocument doc = context.document();

        AccountOpenedEventData data = AccountOpenedEventData.builder()
                .accountId(reply.getId())
                .customerId(reply.getCustomerId())
                .accountNum(reply.getAccountNum())
                .accountType(reply.getAccountType())
                .balance(reply.getBalance())
                .email(doc.getPersonalInfo().getEmail())
                .fullName(doc.getPersonalInfo().getFullName())
                .build();

        onboardingEventPublisher.publish(
                AppConstants.EVENT_ACCOUNT_OPENED, reply.getCustomerId(), data);

        return AccountResponse.builder()
                .id(reply.getId())
                .customerId(reply.getCustomerId())
                .accountNum(reply.getAccountNum())
                .accountType(reply.getAccountType())
                .balance(reply.getBalance())
                .createdAt(reply.getCreatedAt())
                .build();
    }

    private record AccountContext(CustomerProfileDocument document, AccountCreatedReply reply) {
    }
}