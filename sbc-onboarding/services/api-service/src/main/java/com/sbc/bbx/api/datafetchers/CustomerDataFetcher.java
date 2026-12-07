package com.sbc.bbx.api.datafetchers;
//Tầng GraphQL (thư viện Netflix DGS) — chỉ đọc MongoDB
import com.netflix.graphql.dgs.DgsComponent;
import com.netflix.graphql.dgs.DgsData;
import com.netflix.graphql.dgs.DgsDataFetchingEnvironment;
import com.netflix.graphql.dgs.DgsQuery;
import com.netflix.graphql.dgs.InputArgument;
import com.sbc.bbx.api.constants.AppConstants;
import com.sbc.bbx.api.models.entity.AccountInfo;
import com.sbc.bbx.api.models.entity.CustomerProfileDocument;
import com.sbc.bbx.api.repositories.CustomerProfileRepository;
import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.execution.DataFetcherResult;
import graphql.schema.DataFetchingEnvironment;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

@DgsComponent
@RequiredArgsConstructor
public class CustomerDataFetcher {

    private final CustomerProfileRepository customerProfileRepository;

    @DgsQuery
    public Mono<String> health(@InputArgument String id) {
        return Mono.just("OK");
    }

    @DgsQuery
    public Mono<DataFetcherResult<CustomerProfileDocument>> customer(
            @InputArgument String id,
            DgsDataFetchingEnvironment environment) {

        return customerProfileRepository.findById(id)
                .map(document -> DataFetcherResult.<CustomerProfileDocument>newResult()
                        .data(document)
                        .build())
                .switchIfEmpty(Mono.fromSupplier(() -> notFound(environment)));
    }

    @DgsData(parentType = "Customer", field = "createdAt")
    public String customerCreatedAt(DgsDataFetchingEnvironment environment) {
        CustomerProfileDocument customer = environment.getSource();
        return customer.getCreatedAt() == null ? null : customer.getCreatedAt().toString();
    }

    @DgsData(parentType = "Account", field = "createdAt")
    public String accountCreatedAt(DgsDataFetchingEnvironment environment) {
        AccountInfo account = environment.getSource();
        return account.getCreatedAt() == null ? null : account.getCreatedAt().toString();
    }

    private DataFetcherResult<CustomerProfileDocument> notFound(
            DataFetchingEnvironment environment) {

        Map<String, Object> extensions = Map.of(
                "code", AppConstants.ERROR_CUSTOMER_NOT_FOUND,
                "traceId", UUID.randomUUID().toString());

        GraphQLError error = GraphqlErrorBuilder.newError(environment)
                .message("Customer not found")
                .extensions(extensions)
                .build();

        return DataFetcherResult.<CustomerProfileDocument>newResult()
                .error(error)
                .build();
    }
}