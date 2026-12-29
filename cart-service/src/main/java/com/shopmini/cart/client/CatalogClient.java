package com.shopmini.cart.client;

import com.shopmini.cart.dto.CatalogVariantDto;
import com.shopmini.common.dto.ApiResponse;
import com.shopmini.common.exception.AppException;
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

@Component
public class CatalogClient {

    private static final Logger log = LoggerFactory.getLogger(CatalogClient.class);
    private static final ParameterizedTypeReference<ApiResponse<CatalogVariantDto>> VARIANT_RESPONSE_TYPE =
            new ParameterizedTypeReference<>() {
            };

    private final RestClient restClient;

    public CatalogClient(RestClient.Builder restClientBuilder,
                         @Value("${app.catalog.base-url:http://localhost:8082}") String baseUrl) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = restClientBuilder
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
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
            log.error("Catalog service returned error {} for variant {}: {}", ex.getStatusCode(), variantId, ex.getResponseBodyAsString());
            throw new AppException(HttpStatus.BAD_GATEWAY, "Không thể lấy thông tin sản phẩm từ dịch vụ danh mục");
        } catch (RestClientException ex) {
            log.error("Failed to call catalog service for variant {}", variantId, ex);
            throw new AppException(HttpStatus.SERVICE_UNAVAILABLE, "Dịch vụ sản phẩm hiện không khả dụng, vui lòng thử lại sau");
        }
    }
}
