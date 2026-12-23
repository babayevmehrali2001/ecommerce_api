package ecommerce_api.dto.auth;

import ecommerce_api.model.enums.MemberTier;

import java.time.LocalDateTime;

public record UserResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        String phone,
        MemberTier memberTier,
        String avatarUrl,
        Boolean isGuest,
        LocalDateTime createdAt
) {}
