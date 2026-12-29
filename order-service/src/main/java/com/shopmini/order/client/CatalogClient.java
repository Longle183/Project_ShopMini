package com.shopmini.order.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopmini.common.dto.ApiResponse;
import com.shopmini.common.exception.AppException;
import com.shopmini.order.dto.CatalogVariantDto;
import com.shopmini.order.dto.InventoryItemPayload;
import com.shopmini.order.dto.InventoryOperationRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.util.List;

@Component
public class CatalogClient {

    private static final Logger log = LoggerFactory.getLogger(CatalogClient.class);
    private static final ParameterizedTypeReference<ApiResponse<CatalogVariantDto>> VARIANT_RESPONSE_TYPE =
            new ParameterizedTypeReference<>() {
            };
    private static final ParameterizedTypeReference<ApiResponse<Void>> VOID_RESPONSE_TYPE =
            new ParameterizedTypeReference<>() {
            };

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public CatalogClient(RestClient.Builder restClientBuilder,
                         ObjectMapper objectMapper,
                         @Value("${app.catalog.base-url:http://localhost:8082}") String baseUrl) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = restClientBuilder
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
        this.objectMapper = objectMapper;
    }

    public CatalogVariantDto getVariant(Long variantId) {
        try {
            ApiResponse<CatalogVariantDto> response = restClient.get()
                    .uri("/internal/variants/{id}", variantId)
                    .retrieve()
                    .body(VARIANT_RESPONSE_TYPE);

            if (response == null || !response.success() || response.data() == null) {
                throw AppException.notFound("Không tìm thấy biến thể sản phẩm");
            }
            return response.data();
        } catch (HttpClientErrorException.NotFound ex) {
            throw AppException.notFound("Không tìm thấy biến thể sản phẩm");
        } catch (RestClientResponseException ex) {
            throw mapResponseException(ex, "Không thể lấy thông tin sản phẩm từ dịch vụ danh mục");
        } catch (RestClientException ex) {
            log.error("Failed to call catalog service for variant {}", variantId, ex);
            throw new AppException(HttpStatus.SERVICE_UNAVAILABLE, "Dịch vụ sản phẩm hiện không khả dụng, vui lòng thử lại sau");
        }
    }

    public void reserveInventory(Long orderId, List<InventoryItemPayload> items) {
        postInventoryOperation("/internal/inventory/reserve", orderId, items, "Không thể giữ chỗ tồn kho");
    }

    public void confirmInventory(Long orderId, List<InventoryItemPayload> items) {
        postInventoryOperation("/internal/inventory/confirm", orderId, items, "Không thể xác nhận trừ tồn kho");
    }

    public void releaseInventory(Long orderId, List<InventoryItemPayload> items) {
        postInventoryOperation("/internal/inventory/release", orderId, items, "Không thể hoàn trả giữ chỗ tồn kho");
    }

    public void restockInventory(Long orderId, List<InventoryItemPayload> items) {
        postInventoryOperation("/internal/inventory/restock", orderId, items, "Không thể hoàn nhập tồn kho");
    }

    private void postInventoryOperation(String path, Long orderId, List<InventoryItemPayload> items, String fallbackMessage) {
        InventoryOperationRequest request = new InventoryOperationRequest(orderId, items);
        try {
            ApiResponse<Void> response = restClient.post()
                    .uri(path)
                    .body(request)
                    .retrieve()
                    .body(VOID_RESPONSE_TYPE);

            if (response != null && !response.success()) {
                throw AppException.conflict(response.message() != null ? response.message() : fallbackMessage);
            }
        } catch (RestClientResponseException ex) {
            throw mapResponseException(ex, fallbackMessage);
        } catch (RestClientException ex) {
            log.error("Failed to call catalog service {} for order {}", path, orderId, ex);
            throw new AppException(HttpStatus.SERVICE_UNAVAILABLE, "Dịch vụ sản phẩm hiện không khả dụng, vui lòng thử lại sau");
        }
    }

    private AppException mapResponseException(RestClientResponseException ex, String fallbackMessage) {
        String message = extractErrorMessage(ex.getResponseBodyAsString(), fallbackMessage);
        int statusCode = ex.getStatusCode().value();
        HttpStatus resolved = HttpStatus.resolve(statusCode);
        if (resolved == HttpStatus.CONFLICT || resolved == HttpStatus.BAD_REQUEST || resolved == HttpStatus.NOT_FOUND) {
            return new AppException(resolved, message);
        }
        log.error("Catalog service returned error {}: {}", statusCode, ex.getResponseBodyAsString());
        return new AppException(HttpStatus.BAD_GATEWAY, message);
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
