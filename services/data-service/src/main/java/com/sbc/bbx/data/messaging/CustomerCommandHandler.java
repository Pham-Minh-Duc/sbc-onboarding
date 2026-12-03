package com.sbc.bbx.data.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sbc.bbx.data.configurations.nats.NatsConfigurationProperties;
import com.sbc.bbx.data.constants.AppConstants;
import com.sbc.bbx.data.exceptions.BusinessException;
import com.sbc.bbx.data.models.dto.request.CustomerCreateCommand;
import com.sbc.bbx.data.models.dto.response.CustomerCreatedReply;
import com.sbc.bbx.data.models.entity.CustomerEntity;
import com.sbc.bbx.data.repositories.CustomerR2dbcRepository;
import io.nats.client.Connection;
import io.nats.client.Dispatcher;
import io.nats.client.Message;
import io.nats.client.impl.Headers;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.owasp.esapi.ESAPI;
import org.owasp.esapi.Logger;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import reactor.core.Exceptions;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class CustomerCommandHandler {

    private static final Logger logger = ESAPI.getLogger(CustomerCommandHandler.class);

    private final Connection natsConnection;
    private final NatsConfigurationProperties natsConfigs;
    private final CustomerR2dbcRepository customerRepository;
    private final R2dbcEntityTemplate entityTemplate;
    private final ObjectMapper objectMapper;

    private Dispatcher dispatcher;
    private String subject;

    @PostConstruct
    void start() {
        subject = resolveSubject(AppConstants.SUBJECT_CUSTOMER_CREATE);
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
                "Received customer-create requestId=" + requestId);

        if (message.getReplyTo() == null) {
            logger.error(Logger.EVENT_FAILURE,
                    "Request has no replyTo, requestId=" + requestId);
            return;
        }

        parse(message)
                .flatMap(this::createCustomer)
                .subscribe(
                        entity -> replySuccess(message, entity, requestId),
                        error -> replyFailure(message, error, requestId));
    }

    private Mono<CustomerCreateCommand> parse(Message message) {
        CustomerCreateCommand command;
        try {
            command = objectMapper.readValue(message.getData(), CustomerCreateCommand.class);
        } catch (IOException e) {
            return Mono.error(new BusinessException(
                    AppConstants.ERROR_VALIDATION,
                    "Malformed customer-create payload",
                    HttpStatus.BAD_REQUEST));
        }
        if (isBlank(command.getEmail())
                || isBlank(command.getMobile())
                || isBlank(command.getFullName())) {
            return Mono.error(new BusinessException(
                    AppConstants.ERROR_VALIDATION,
                    "email, mobile and fullName are required",
                    HttpStatus.BAD_REQUEST));
        }
        return Mono.just(command);
    }

    private Mono<CustomerEntity> createCustomer(CustomerCreateCommand command) {
        return assertNotDuplicate(command)
                .then(Mono.fromSupplier(() -> toEntity(command)))
                .flatMap(entity -> entityTemplate.insert(entity))
                .onErrorMap(DataIntegrityViolationException.class, ex -> duplicate());
    }

    private Mono<Void> assertNotDuplicate(CustomerCreateCommand command) {
        return failIfExists(customerRepository.existsByEmail(command.getEmail()))
                .then(failIfExists(customerRepository.existsByMobile(command.getMobile())));
    }

    private Mono<Void> failIfExists(Mono<Boolean> exists) {
        return exists.flatMap(found -> found
                ? Mono.<Void>error(duplicate())
                : Mono.<Void>empty());
    }

    private CustomerEntity toEntity(CustomerCreateCommand command) {
        CustomerEntity entity = new CustomerEntity();
        entity.setId(UUID.randomUUID());
        entity.setEmail(command.getEmail());
        entity.setMobile(command.getMobile());
        entity.setFullName(command.getFullName());
        entity.setCreatedAt(Instant.now());
        return entity;
    }

    private void replySuccess(Message message, CustomerEntity entity, String requestId) {
        CustomerCreatedReply reply = new CustomerCreatedReply(
                entity.getId().toString(),
                entity.getEmail(),
                entity.getMobile(),
                entity.getFullName(),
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
                    "Replied SUCCESS customerId=" + entity.getId() + " requestId=" + requestId);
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
                    "customer-create failed requestId=" + requestId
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

    private BusinessException duplicate() {
        return new BusinessException(
                AppConstants.ERROR_DUPLICATE_CUSTOMER,
                "Customer with same email or mobile already exists",
                HttpStatus.CONFLICT);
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