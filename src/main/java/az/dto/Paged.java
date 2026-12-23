package ecommerce_api.dto;

public record Paged<T>(T data, Pagination pagination) {}
