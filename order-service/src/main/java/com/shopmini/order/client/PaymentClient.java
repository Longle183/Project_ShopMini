package com.shopmini.order.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopmini.common.dto.ApiResponse;
import com.shopmini.common.exception.AppException;
import com.shopmini.order.dto.PaymentCreateRequest;
import com.shopmini.order.dto.PaymentCreateResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;

@Component
public class PaymentClient {

    private static final Logger log = LoggerFactory.getLogger(PaymentClient.class);
    private static final ParameterizedTypeReference<ApiResponse<PaymentCreateResponse>> PAYMENT_RESPONSE_TYPE =
            new ParameterizedTypeReference<>() {
            };

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public PaymentClient(RestClient.Builder restClientBuilder,
                         ObjectMapper objectMapper,
                         @Value("${app.payment.base-url:http://localhost:8085}") String baseUrl) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = restClientBuilder
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
        this.objectMapper = objectMapper;
    }

    public PaymentCreateResponse createPayment(PaymentCreateRequest request) {
        try {
            ApiResponse<PaymentCreateResponse> response = restClient.post()
                    .uri("/internal/payments")
                    .body(request)
                    .retrieve()
                    .body(PAYMENT_RESPONSE_TYPE);

            if (response == null || !response.success() || response.data() == null) {
                throw new AppException(HttpStatus.BAD_GATEWAY, "Không thể khởi tạo giao dịch thanh toán");
            }
            return response.data();
        } catch (RestClientResponseException ex) {
            String message = extractErrorMessage(ex.getResponseBodyAsString(), "Không thể khởi tạo giao dịch thanh toán");
            int statusCode = ex.getStatusCode().value();
            HttpStatus resolved = HttpStatus.resolve(statusCode);
            if (resolved == HttpStatus.BAD_REQUEST || resolved == HttpStatus.CONFLICT) {
                throw new AppException(resolved, message);
            }
            log.error("Payment service returned error {} for order {}: {}", statusCode, request.orderId(), ex.getResponseBodyAsString());
            throw new AppException(HttpStatus.BAD_GATEWAY, message);
        } catch (RestClientException ex) {
            log.error("Failed to call payment service for order {}", request.orderId(), ex);
            throw new AppException(HttpStatus.SERVICE_UNAVAILABLE, "Dịch vụ thanh toán hiện không khả dụng, vui lòng thử lại sau");
        }
    }

    private String extractErrorMessage(String body, String fallback) {
        if (body == null || body.isBlank()) {
            return fallback;
        }
        try {
            JsonNode root = objectMapper.readTree(body);
            JsonNode msg = root.get("message");
            if (msg != null && !msg.asText().isBlank()) {
                return msg.asText();
            }
        } catch (Exception ignored) {
            // Fall through to fallback
        }
        return fallback;
    }
}
