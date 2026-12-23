package ecommerce_api.service;

import ecommerce_api.dto.auth.*;
import ecommerce_api.exception.ApiException;
import ecommerce_api.model.RefreshToken;
import ecommerce_api.model.User;
import ecommerce_api.repository.RefreshTokenRepository;
import ecommerce_api.repository.UserRepository;
import ecommerce_api.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)*\\.[a-zA-Z]{2,}$");
    private static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;

    @Value("${jwt.refresh-token-expires-days}")
    private int refreshTokenDays;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (request == null) {
            request = new RegisterRequest();
        }

        String firstName = clean(request.getFirstName());
        String lastName = clean(request.getLastName());
        String email = clean(request.getEmail()).toLowerCase();
        String password = request.getPassword() == null ? "" : request.getPassword();

        if (firstName.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "First name is required");
        }
        if (lastName.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Last name is required");
        }
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid email format");
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password must be at least 8 characters");
        }
        if (userRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email already in use");
        }

        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        user = userRepository.save(user);

        return createTokens(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        if (request == null) {
            request = new LoginRequest();
        }

        String email = clean(request.getEmail()).toLowerCase();
        String password = request.getPassword() == null ? "" : request.getPassword();

        if (email.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Email is required");
        }
        if (password.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password is required");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        if (user.getPasswordHash() == null || !passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        refreshTokenRepository.deleteByUserId(user.getId());
        return createTokens(user);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        String token = request == null ? null : request.getRefreshToken();

        if (token == null || token.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Refresh token is required");
        }

        RefreshToken stored = refreshTokenRepository.findByToken(token)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid refresh token"));

        if (stored.getExpiresAt().isBefore(LocalDateTime.now())) {
            refreshTokenRepository.deleteByToken(token);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token expired");
        }

        User user = userRepository.findById(stored.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid refresh token"));

        refreshTokenRepository.deleteByToken(token);

        AuthResponse response = createTokens(user);
        response.setUser(null);
        return response;
    }

    @Transactional
    public void logout(RefreshTokenRequest request) {
        String token = request == null ? null : request.getRefreshToken();
        if (token != null && !token.isBlank()) {
            refreshTokenRepository.deleteByToken(token);
        }
    }

    @Transactional(readOnly = true)
    public UserResponse getMe(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        return toUserResponse(user);
    }

    private AuthResponse createTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user);
        String refreshTokenValue = jwtService.generateRefreshToken();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUserId(user.getId());
        refreshToken.setToken(refreshTokenValue);
        refreshToken.setExpiresAt(LocalDateTime.now().plusDays(refreshTokenDays));
        refreshTokenRepository.save(refreshToken);

        return new AuthResponse(toUserResponse(user), accessToken, refreshTokenValue,
                jwtService.getExpiresInSeconds());
    }

    private UserResponse toUserResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getPhone(),
                user.getMemberTier(),
                user.getAvatarUrl(),
                user.isGuest(),
                user.getCreatedAt()
        );
    }

    private String clean(String value) {
        return value == null ? "" : value.trim();
    }
}
