package ecommerce_api.dto;

public record Pagination(int page, int limit, long total, int totalPages) {

    public static Pagination of(int page, int limit, long total) {
        int totalPages = (int) Math.ceil((double) total / limit);
        return new Pagination(page, limit, total, totalPages);
    }
}
