package com.sbc.bbx.api.connectors.impl;
//gửi NATS request-reply (subject data.customer.create / data.account.create),
// thêm header x-request-id,
// đọc reply (status, error-code),
// map lỗi thành BusinessException (409/422/502/504...)
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sbc.bbx.api.configurations.nats.NatsConfigurationProperties;
import com.sbc.bbx.api.connectors.DataServiceGateway;
import com.sbc.bbx.api.constants.AppConstants;
import com.sbc.bbx.api.exceptions.BusinessException;
import com.sbc.bbx.api.models.dto.request.CreateCustomerRequest;
import com.sbc.bbx.api.models.dto.response.CustomerCreatedReply;
import com.sbc.bbx.api.models.dto.request.CreateAccountRequest;
import com.sbc.bbx.api.models.dto.response.AccountCreatedReply;
import io.nats.client.Connection;
import io.nats.client.JetStreamStatusException;
import io.nats.client.Message;
import io.nats.client.impl.Headers;
import java.io.IOException;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.TimeoutException;
import lombok.RequiredArgsConstructor;
import org.owasp.esapi.ESAPI;
import org.owasp.esapi.Logger;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import reactor.core.Exceptions;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class DataServiceGatewayImpl implements DataServiceGateway {

    private static final Logger logger = ESAPI.getLogger(DataServiceGatewayImpl.class);

    private final Connection natsConnection;
    private final NatsConfigurationProperties natsConfigs;
    private final ObjectMapper objectMapper;

    @Override
    public Mono<CustomerCreatedReply> createCustomer(CreateCustomerRequest request) {
        String subject = resolveSubject(AppConstants.SUBJECT_CUSTOMER_CREATE);
        String requestId = UUID.randomUUID().toString();
        Duration timeout = Duration.ofMillis(natsConfigs.getRequestTimeoutMs());

        byte[] payload;
        try {
            payload = objectMapper.writeValueAsBytes(request);
        } catch (IOException e) {
            return Mono.error(new BusinessException(
                    AppConstants.ERROR_INTERNAL,
                    "Cannot serialize customer request",
                    HttpStatus.INTERNAL_SERVER_ERROR));
        }

        Headers headers = new Headers().add(AppConstants.HEADER_REQUEST_ID, requestId);

        logger.info(Logger.EVENT_SUCCESS,
                "NATS request subject=" + subject + " requestId=" + requestId);

        return Mono.fromFuture(
                        () -> natsConnection.requestWithTimeout(subject, headers, payload, timeout))
                .flatMap(this::toReply)
                .onErrorMap(this::toGatewayException);
    }

    private Mono<CustomerCreatedReply> toReply(Message message) {
        Headers replyHeaders = message.getHeaders();
        String status =
                replyHeaders == null ? null : replyHeaders.getFirst(AppConstants.HEADER_STATUS);

        if (AppConstants.REPLY_STATUS_FAILED.equalsIgnoreCase(status)) {
            return Mono.error(toBusinessException(replyHeaders));
        }
        if (!AppConstants.REPLY_STATUS_SUCCESS.equalsIgnoreCase(status)) {
            return Mono.error(new BusinessException(
                    AppConstants.ERROR_DATA_SERVICE,
                    "Invalid reply from data service",
                    HttpStatus.BAD_GATEWAY));
        }

        try {
            CustomerCreatedReply reply =
                    objectMapper.readValue(message.getData(), CustomerCreatedReply.class);
            if (reply.getId() == null || reply.getId().isBlank()) {
                return Mono.error(new BusinessException(
                        AppConstants.ERROR_DATA_SERVICE,
                        "Data service reply has no customer id",
                        HttpStatus.BAD_GATEWAY));
            }
            return Mono.just(reply);
        } catch (IOException e) {
            return Mono.error(new BusinessException(
                    AppConstants.ERROR_DATA_SERVICE,
                    "Malformed reply from data service",
                    HttpStatus.BAD_GATEWAY));
        }
    }

    private BusinessException toBusinessException(Headers headers) {
        String errorCode = headers.getFirst(AppConstants.HEADER_ERROR_CODE);
        String errorMessage = headers.getFirst(AppConstants.HEADER_ERROR_MESSAGE);

        String code = errorCode == null ? AppConstants.ERROR_DATA_SERVICE : errorCode;
        String message = errorMessage == null ? "Data service error" : errorMessage;

        HttpStatus status = switch (code) {
            case AppConstants.ERROR_DUPLICATE_CUSTOMER -> HttpStatus.CONFLICT;
            case AppConstants.ERROR_CUSTOMER_NOT_FOUND,
                 AppConstants.ERROR_IDV_NOT_PASSED,
                 AppConstants.ERROR_ACCOUNT_ALREADY_EXISTS -> HttpStatus.UNPROCESSABLE_ENTITY;
            default -> HttpStatus.BAD_GATEWAY;
        };
        return new BusinessException(code, message, status);
    }

    private BusinessException toGatewayException(Throwable error) {
        Throwable cause = Exceptions.unwrap(error);
        if (cause instanceof BusinessException businessException) {
            return businessException;
        }
        if (cause instanceof TimeoutException) {
            return new BusinessException(
                    AppConstants.ERROR_DATA_SERVICE_TIMEOUT,
                    "Data service request timed out",
                    HttpStatus.GATEWAY_TIMEOUT);
        }
        if (cause instanceof JetStreamStatusException) {
            return new BusinessException(
                    AppConstants.ERROR_DATA_SERVICE,
                    "Data service is not available",
                    HttpStatus.BAD_GATEWAY);
        }
        return new BusinessException(
                AppConstants.ERROR_DATA_SERVICE,
                "Failed to call data service",
                HttpStatus.BAD_GATEWAY);
    }

    private String resolveSubject(String key) {
        String subject =
                natsConfigs.getSubjects() == null ? null : natsConfigs.getSubjects().get(key);
        if (subject == null || subject.isBlank()) {
            throw new IllegalStateException("Missing configuration: nats.subjects." + key);
        }
        return subject;
    }


    @Override
    public Mono<AccountCreatedReply> createAccount(CreateAccountRequest request) {
        String subject = resolveSubject(AppConstants.SUBJECT_ACCOUNT_CREATE);
        String requestId = UUID.randomUUID().toString();
        Duration timeout = Duration.ofMillis(natsConfigs.getRequestTimeoutMs());

        byte[] payload;
        try {
            payload = objectMapper.writeValueAsBytes(request);
        } catch (IOException e) {
            return Mono.error(new BusinessException(
                    AppConstants.ERROR_INTERNAL,
                    "Cannot serialize account request",
                    HttpStatus.INTERNAL_SERVER_ERROR));
        }

        Headers headers = new Headers().add(AppConstants.HEADER_REQUEST_ID, requestId);
        logger.info(Logger.EVENT_SUCCESS,
                "NATS request subject=" + subject + " requestId=" + requestId);

        return Mono.fromFuture(
                        () -> natsConnection.requestWithTimeout(subject, headers, payload, timeout))
                .flatMap(this::toAccountReply)
                .onErrorMap(this::toGatewayException);
    }

    private Mono<AccountCreatedReply> toAccountReply(Message message) {
        Headers replyHeaders = message.getHeaders();
        String status =
                replyHeaders == null ? null : replyHeaders.getFirst(AppConstants.HEADER_STATUS);

        if (AppConstants.REPLY_STATUS_FAILED.equalsIgnoreCase(status)) {
            return Mono.error(toBusinessException(replyHeaders));
        }
        if (!AppConstants.REPLY_STATUS_SUCCESS.equalsIgnoreCase(status)) {
            return Mono.error(new BusinessException(
                    AppConstants.ERROR_DATA_SERVICE,
                    "Invalid reply from data service",
                    HttpStatus.BAD_GATEWAY));
        }

        try {
            AccountCreatedReply reply =
                    objectMapper.readValue(message.getData(), AccountCreatedReply.class);
            if (reply.getId() == null || reply.getId().isBlank()) {
                return Mono.error(new BusinessException(
                        AppConstants.ERROR_DATA_SERVICE,
                        "Data service reply has no account id",
                        HttpStatus.BAD_GATEWAY));
            }
            return Mono.just(reply);
        } catch (IOException e) {
            return Mono.error(new BusinessException(
                    AppConstants.ERROR_DATA_SERVICE,
                    "Malformed reply from data service",
                    HttpStatus.BAD_GATEWAY));
        }
    }
}