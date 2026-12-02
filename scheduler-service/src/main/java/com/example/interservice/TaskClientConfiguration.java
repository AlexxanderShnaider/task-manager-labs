package com.example.interservice;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
public class TaskClientConfiguration {

    @Bean(destroyMethod = "close")
    TaskPorts.Adapter taskRemoteAdapter(
            @Value("${app.task-client.transport:http}") String transport,
            @Value("${app.task-client.http.base-url:http://localhost:8080}") String httpUrl,
            @Value("${app.task-client.http.connect-timeout-ms:1000}") int connectMs,
            @Value("${app.task-client.http.read-timeout-ms:1500}") int readMs,
            @Value("${app.task-client.grpc.target:localhost:9090}") String grpcTarget,
            @Value("${app.task-client.grpc.deadline-ms:1500}") long deadlineMs) {

        if (connectMs <= 0 || readMs <= 0 || deadlineMs <= 0) {
            throw new IllegalArgumentException(
                    "Client timeout values must be positive");
        }

        return switch (transport) {
            case "http" -> httpAdapter(httpUrl, connectMs, readMs);
            case "grpc" -> new GrpcTaskAdapter(grpcTarget, deadlineMs);
            default -> throw new IllegalArgumentException(
                    "Unsupported task-client transport: " + transport);
        };
    }

    private TaskPorts.Adapter httpAdapter(
            String baseUrl, int connectMs, int readMs) {

        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(connectMs);
        requestFactory.setReadTimeout(readMs);

        RestClient restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();

        TaskHttpApi client = HttpServiceProxyFactory
                .builderFor(RestClientAdapter.create(restClient))
                .build()
                .createClient(TaskHttpApi.class);

        return new HttpTaskAdapter(client);
    }
}
