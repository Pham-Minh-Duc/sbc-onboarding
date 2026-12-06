package com.sbc.bbx.data.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sbc.bbx.data.configurations.nats.NatsConfigurationProperties;
import com.sbc.bbx.data.constants.AppConstants;
import com.sbc.bbx.data.exceptions.BusinessException;
import com.sbc.bbx.data.models.dto.request.AccountCreateCommand;
import com.sbc.bbx.data.models.dto.response.AccountCreatedReply;
import com.sbc.bbx.data.models.entity.AccountEntity;
import com.sbc.bbx.data.models.entity.TransactionLogEntity;
import com.sbc.bbx.data.repositories.AccountR2dbcRepository;
import com.sbc.bbx.data.repositories.CustomerR2dbcRepository;
import io.nats.client.Connection;
import io.nats.client.Dispatcher;
import io.nats.client.Message;
import io.nats.client.impl.Headers;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import lombok.RequiredArgsConstructor;
import org.owasp.esapi.ESAPI;
import org.owasp.esapi.Logger;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.Exceptions;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class AccountCommandHandler {

    private static final Logger logger = ESAPI.getLogger(AccountCommandHandler.class);
    private static final int MAX_ACCOUNT_NUM_RETRY = 5;

    private final Connection natsConnection;
    private final NatsConfigurationProperties natsConfigs;
    private final CustomerR2dbcRepository customerRepository;
    private final AccountR2dbcRepository accountRepository;
    private final R2dbcEntityTemplate entityTemplate;
    private final TransactionalOperator transactionalOperator;
    private final ObjectMapper objectMapper;

    private Dispatcher dispatcher;
    private String subject;

    @PostConstruct
    void start() {
        subject = resolveSubject(AppConstants.SUBJECT_ACCOUNT_CREATE);
        dispatcher = natsConnection.createDispatcher(this::onMessage);
        dispatcher.subscribe(subject, natsConfigs.getQueueGroup());
        logger.info(Logger.EVENT_SUCCESS,
                "Subscribed subject=" + subject + " queue=" + natsConfigs.getQueueGroup());
    }

    @PreDestroy
    void stop() {
        if (dispatcher != null && subject != null) {
            dispatcher.unsubscribe(subject);
            logger.info(Logger.EVENT_SUCCESS, "Unsubscribed subject=" + subject);
        }
    }

    private void onMessage(Message message) {
        String requestId = firstHeader(message, AppConstants.HEADER_REQUEST_ID);
        logger.info(Logger.EVENT_SUCCESS,
                "Received account-create requestId=" + requestId);

        if (message.getReplyTo() == null) {
            logger.error(Logger.EVENT_FAILURE,
                    "Request has no replyTo, requestId=" + requestId);
            return;
        }

        parse(message)
                .flatMap(this::createAccount)
                .subscribe(
                        entity -> replySuccess(message, entity, requestId),
                        error -> replyFailure(message, error, requestId));
    }

    private Mono<AccountCreateCommand> parse(Message message) {
        AccountCreateCommand command;
        try {
            command = objectMapper.readValue(message.getData(), AccountCreateCommand.class);
        } catch (IOException e) {
            return Mono.error(new BusinessException(
                    AppConstants.ERROR_VALIDATION,
                    "Malformed account-create payload",
                    HttpStatus.BAD_REQUEST));
        }
        if (isBlank(command.getCustomerId()) || isBlank(command.getAccountType())) {
            return Mono.error(new BusinessException(
                    AppConstants.ERROR_VALIDATION,
                    "customerId and accountType are required",
                    HttpStatus.BAD_REQUEST));
        }
        if (!"SAVINGS".equals(command.getAccountType())
                && !"CURRENT".equals(command.getAccountType())) {
            return Mono.error(new BusinessException(
                    AppConstants.ERROR_VALIDATION,
                    "accountType must be SAVINGS or CURRENT",
                    HttpStatus.BAD_REQUEST));
        }
        return Mono.just(command);
    }

    private Mono<AccountEntity> createAccount(AccountCreateCommand command) {
        UUID customerId;
        try {
            customerId = UUID.fromString(command.getCustomerId());
        } catch (IllegalArgumentException e) {
            return Mono.error(new BusinessException(
                    AppConstants.ERROR_VALIDATION,
                    "customerId must be a valid UUID",
                    HttpStatus.BAD_REQUEST));
        }

        return customerRepository.existsById(customerId)
                .flatMap(exists -> Boolean.TRUE.equals(exists)
                        ? Mono.<Void>empty()
                        : Mono.error(new BusinessException(
                        AppConstants.ERROR_CUSTOMER_NOT_FOUND,
                        "Customer not found",
                        HttpStatus.UNPROCESSABLE_ENTITY)))
                .then(accountRepository.existsByCustomerId(customerId))
                .flatMap(exists -> Boolean.TRUE.equals(exists)
                        ? Mono.error(new BusinessException(
                        AppConstants.ERROR_ACCOUNT_ALREADY_EXISTS,
                        "Customer already has an account",
                        HttpStatus.UNPROCESSABLE_ENTITY))
                        : createWithRetry(customerId, command.getAccountType(), 0));
    }

    private Mono<AccountEntity> createWithRetry(UUID customerId, String accountType, int attempt) {
        AccountEntity account = new AccountEntity();
        account.setId(UUID.randomUUID());
        account.setCustomerId(customerId);
        account.setAccountNum(generateAccountNum());
        account.setType(accountType);
        account.setBalance(BigDecimal.ZERO.setScale(2));
        account.setCreatedAt(Instant.now());

        TransactionLogEntity log = new TransactionLogEntity();
        log.setId(UUID.randomUUID());
        log.setAccountId(account.getId());
        log.setAction(AppConstants.ACTION_ACCOUNT_OPENED);
        log.setCreatedAt(Instant.now());

        Mono<AccountEntity> tx = entityTemplate.insert(account)
                .flatMap(saved -> entityTemplate.insert(log).thenReturn(saved));

        return transactionalOperator.transactional(tx)
                .onErrorResume(DataIntegrityViolationException.class, ex -> {
                    if (attempt < MAX_ACCOUNT_NUM_RETRY) {
                        logger.info(Logger.EVENT_SUCCESS,
                                "Retry account creation attempt=" + (attempt + 1)
                                        + " customerId=" + customerId);
                        return accountRepository.existsByCustomerId(customerId)
                                .flatMap(exists -> Boolean.TRUE.equals(exists)
                                        ? Mono.error(new BusinessException(
                                        AppConstants.ERROR_ACCOUNT_ALREADY_EXISTS,
                                        "Customer already has an account",
                                        HttpStatus.UNPROCESSABLE_ENTITY))
                                        : createWithRetry(customerId, accountType, attempt + 1));
                    }
                    return Mono.error(new BusinessException(
                            AppConstants.ERROR_INTERNAL,
                            "Failed to create account after retries",
                            HttpStatus.INTERNAL_SERVER_ERROR));
                });
    }

    private String generateAccountNum() {
        long number = ThreadLocalRandom.current().nextLong(1_000_000_000L, 10_000_000_000L);
        return String.valueOf(number);
    }

    private void replySuccess(Message message, AccountEntity entity, String requestId) {
        AccountCreatedReply reply = new AccountCreatedReply(
                entity.getId().toString(),
                entity.getCustomerId().toString(),
                entity.getAccountNum(),
                entity.getType(),
                entity.getBalance(),
                entity.getCreatedAt());

        Headers headers = new Headers()
                .add(AppConstants.HEADER_STATUS, AppConstants.REPLY_STATUS_SUCCESS);
        if (requestId != null) {
            headers.add(AppConstants.HEADER_REQUEST_ID, requestId);
        }

        try {
            natsConnection.publish(
                    message.getReplyTo(), headers, objectMapper.writeValueAsBytes(reply));
            logger.info(Logger.EVENT_SUCCESS,
                    "Replied SUCCESS accountId=" + entity.getId() + " requestId=" + requestId);
        } catch (Exception e) {
            logger.error(Logger.EVENT_FAILURE,
                    "Failed to publish success reply requestId=" + requestId
                            + ": " + e.getMessage());
        }
    }

    private void replyFailure(Message message, Throwable error, String requestId) {
        Throwable cause = Exceptions.unwrap(error);
        String code = AppConstants.ERROR_INTERNAL;
        String text = "Unexpected error";

        if (cause instanceof BusinessException businessException) {
            code = businessException.getErrorCode();
            text = businessException.getMessage();
        } else {
            logger.error(Logger.EVENT_FAILURE,
                    "account-create failed requestId=" + requestId
                            + ": " + cause.getMessage());
        }

        Headers headers = new Headers()
                .add(AppConstants.HEADER_STATUS, AppConstants.REPLY_STATUS_FAILED)
                .add(AppConstants.HEADER_ERROR_CODE, code)
                .add(AppConstants.HEADER_ERROR_MESSAGE, text);
        if (requestId != null) {
            headers.add(AppConstants.HEADER_REQUEST_ID, requestId);
        }

        try {
            natsConnection.publish(message.getReplyTo(), headers, new byte[0]);
            logger.info(Logger.EVENT_SUCCESS,
                    "Replied FAILED code=" + code + " requestId=" + requestId);
        } catch (Exception e) {
            logger.error(Logger.EVENT_FAILURE,
                    "Failed to publish failure reply requestId=" + requestId
                            + ": " + e.getMessage());
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String firstHeader(Message message, String name) {
        Headers headers = message.getHeaders();
        return headers == null ? null : headers.getFirst(name);
    }

    private String resolveSubject(String key) {
        String value =
                natsConfigs.getSubjects() == null ? null : natsConfigs.getSubjects().get(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing configuration: nats.subjects." + key);
        }
        return value;
    }
}