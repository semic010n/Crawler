package com.esdi.crawler.integration;

import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class EsdiRegistrationClient {

        private final RestClient client;

        public EsdiRegistrationClient(
                        @Value("${app.crawler.esdi.base-url}") String baseUrl) {

                SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();

                requestFactory.setConnectTimeout(5_000);
                requestFactory.setReadTimeout(300_000);

                this.client = RestClient.builder()
                                .baseUrl(baseUrl)
                                .requestFactory(requestFactory)
                                .build();
        }

        public RegistrationResponse register(
                        String filePath,
                        UUID categoryId,
                        UUID locationDivisionId) {

                RegistrationRequest request = new RegistrationRequest(
                                filePath,
                                categoryId,
                                locationDivisionId,
                                "crawler");

                RegistrationResponse response = client.post()
                                .uri("/internal/datasets/register")
                                .body(request)
                                .retrieve()
                                .body(RegistrationResponse.class);

                if (response == null) {
                        throw new IllegalStateException(
                                        "ESDI returned an empty registration response");
                }

                return response;
        }

        public record RegistrationRequest(
                        String filePath,
                        UUID categoryId,
                        UUID locationDivisionId,
                        String createdBy) {
        }

        public record RegistrationResponse(
                        UUID resourceId,
                        Long datasetId,
                        UUID intakeId,
                        boolean created,
                        String registrationStatus) {
        }
}