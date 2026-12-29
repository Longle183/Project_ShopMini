package com.shopmini.order.client;

import com.shopmini.common.dto.ApiResponse;
import com.shopmini.common.exception.AppException;
import com.shopmini.order.dto.CartDto;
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
public class CartClient {

    private static final Logger log = LoggerFactory.getLogger(CartClient.class);
    private static final ParameterizedTypeReference<ApiResponse<CartDto>> CART_RESPONSE_TYPE =
            new ParameterizedTypeReference<>() {
            };

    private final RestClient restClient;

    public CartClient(RestClient.Builder restClientBuilder,
                      @Value("${app.cart.base-url:http://localhost:8083}") String baseUrl) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = restClientBuilder
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    public CartDto getCart(Long userId) {
        try {
            ApiResponse<CartDto> response = restClient.get()
                    .uri("/internal/cart/{userId}", userId)
                    .retrieve()
                    .body(CART_RESPONSE_TYPE);

            if (response == null || !response.success() || response.data() == null) {
                throw AppException.badRequest("Không thể lấy thông tin giỏ hàng");
            }
            return response.data();
        } catch (RestClientResponseException ex) {
            log.error("Cart service returned error {} for user {}: {}", ex.getStatusCode(), userId, ex.getResponseBodyAsString());
            throw new AppException(HttpStatus.BAD_GATEWAY, "Không thể lấy thông tin giỏ hàng từ dịch vụ giỏ hàng");
        } catch (RestClientException ex) {
            log.error("Failed to call cart service for user {}", userId, ex);
            throw new AppException(HttpStatus.SERVICE_UNAVAILABLE, "Dịch vụ giỏ hàng hiện không khả dụng, vui lòng thử lại sau");
        }
    }

    public void clearCart(Long userId) {
        restClient.delete()
                .uri("/internal/cart/{userId}", userId)
                .retrieve()
                .toBodilessEntity();
    }
}
