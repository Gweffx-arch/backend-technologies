package com.example.scheduler.config;

import com.example.scheduler.adapter.grpc.GrpcCatalogAdapter;
import com.example.scheduler.adapter.http.CatalogHttpExchangeClient;
import com.example.scheduler.adapter.http.HttpCatalogAdapter;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
@EnableConfigurationProperties(CatalogClientProperties.class)
public class CatalogClientConfig {

    @Bean("rawCatalogAdapter")
    public Object rawCatalogAdapter(CatalogClientProperties props) {
        if (props.transport() == null) {
            throw new IllegalStateException("Property 'catalog.client.transport' must be specified ('http' or 'grpc')");
        }

        return switch (props.transport().trim().toLowerCase()) {
            case "http" -> createHttpAdapter(props.rest());
            case "grpc" -> createGrpcAdapter(props.grpc());
            default -> throw new IllegalStateException(
                    "Unsupported catalog.client.transport='" + props.transport() + "'. Allowed values: http, grpc"
            );
        };
    }

    private HttpCatalogAdapter createHttpAdapter(CatalogClientProperties.RestProperties restProps) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(restProps.connectTimeout());
        requestFactory.setReadTimeout(restProps.readTimeout());

        RestClient restClient = RestClient.builder()
                .baseUrl(restProps.baseUrl())
                .requestFactory(requestFactory)
                .build();

        HttpServiceProxyFactory factory = HttpServiceProxyFactory
                .builderFor(RestClientAdapter.create(restClient))
                .build();

        CatalogHttpExchangeClient exchangeClient = factory.createClient(CatalogHttpExchangeClient.class);
        return new HttpCatalogAdapter(exchangeClient);
    }

    private GrpcCatalogAdapter createGrpcAdapter(CatalogClientProperties.GrpcProperties grpcProps) {
        ManagedChannel channel = ManagedChannelBuilder
                .forAddress(grpcProps.host(), grpcProps.port())
                .usePlaintext()
                .build();

        return new GrpcCatalogAdapter(channel, grpcProps.deadline());
    }
}