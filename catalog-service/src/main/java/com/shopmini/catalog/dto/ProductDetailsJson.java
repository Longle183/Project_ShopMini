package com.shopmini.catalog.dto;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;

public final class ProductDetailsJson {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<List<ProductSpecItem>> SPEC_LIST_TYPE = new TypeReference<>() {};
    private static final TypeReference<List<String>> STRING_LIST_TYPE = new TypeReference<>() {};

    private ProductDetailsJson() {
    }

    public static String writeSpecs(List<ProductSpecItem> specs) {
        if (specs == null) {
            return null;
        }
        List<ProductSpecItem> cleaned = specs.stream()
                .filter(s -> s != null && s.label() != null && !s.label().isBlank()
                        && s.value() != null && !s.value().isBlank())
                .map(s -> new ProductSpecItem(s.label().trim(), s.value().trim()))
                .toList();
        return toJson(cleaned);
    }

    public static List<ProductSpecItem> readSpecs(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return MAPPER.readValue(json, SPEC_LIST_TYPE);
        } catch (JsonProcessingException e) {
            return List.of();
        }
    }

    public static String writeStrings(List<String> items) {
        if (items == null) {
            return null;
        }
        List<String> cleaned = items.stream()
                .filter(s -> s != null && !s.isBlank())
                .map(String::trim)
                .toList();
        return toJson(cleaned);
    }

    public static List<String> readStrings(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return MAPPER.readValue(json, STRING_LIST_TYPE);
        } catch (JsonProcessingException e) {
            return List.of();
        }
    }

    private static String toJson(Object value) {
        try {
            return MAPPER.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            return "[]";
        }
    }
}
