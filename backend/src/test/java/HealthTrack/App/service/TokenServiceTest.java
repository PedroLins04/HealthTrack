package HealthTrack.App.service;

import HealthTrack.App.domain.entity.User;
import HealthTrack.App.dto.login.LoginResponseDTO;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.spec.SecretKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

public class TokenServiceTest {

    private static final byte[] KEY_BYTES = new byte[32];
    private static final SecretKeySpec KEY = new SecretKeySpec(KEY_BYTES, "HmacSHA256");

    private final JwtDecoder decoder = NimbusJwtDecoder.withSecretKey(KEY)
            .macAlgorithm(MacAlgorithm.HS256).build();

    private TokenService tokenService;
    private User user;
    private final UUID uuid = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(KEY));
        tokenService = new TokenService(encoder);
        ReflectionTestUtils.setField(tokenService, "expirationMinutes", 60L);

        user = new User("Test", "test@gmail.com", "hashed");
        ReflectionTestUtils.setField(user, "id", uuid);
    }

    @Test
    @DisplayName("Generate: response carries userId, Bearer type and expiration in seconds")
    void generate_response() {
        LoginResponseDTO response = tokenService.generate(user);

        assertThat(response.userid()).isEqualTo(uuid);
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(3600);
        assertThat(response.accessToken()).isNotBlank();
    }

    @Test
    @DisplayName("Generate: token is signed, subject is the user id and it expires in 60 minutes")
    void generate_tokenContent() {
        Jwt jwt = decoder.decode(tokenService.generate(user).accessToken());

        assertThat(jwt.getSubject()).isEqualTo(uuid.toString());
        assert jwt.getIssuedAt() != null;
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt()))
                .isEqualTo(Duration.ofMinutes(60));
    }

    @Test
    @DisplayName("Generate: token signed with another key is rejected by the decoder")
    void generate_wrongKeyRejected() {
        byte[] otherBytes = new byte[32];
        otherBytes[0] = 1;
        JwtDecoder otherDecoder = NimbusJwtDecoder
                .withSecretKey(new SecretKeySpec(otherBytes, "HmacSHA256"))
                .macAlgorithm(MacAlgorithm.HS256).build();

        String token = tokenService.generate(user).accessToken();

        assertThatThrownBy(() -> otherDecoder.decode(token))
                .isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("Generate: expired token is rejected")
    void generate_expiredRejected() {
        JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(KEY));
        Instant past = Instant.now().minus(10, ChronoUnit.MINUTES);

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(uuid.toString())
                .issuedAt(past)
                .expiresAt(past.plus(5, ChronoUnit.MINUTES))
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String expiredToken = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        assertThatThrownBy(() -> decoder.decode(expiredToken))
                .isInstanceOf(JwtException.class);
    }
}
