package cvb.backend.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TokenServiceTest {

    private final TokenService tokenService = new TokenService("test-only-token-key-for-unit-tests-32");

    @Test
    void createsAndVerifiesTokenForUserId() {
        String token = tokenService.createToken(42L);
        assertThat(tokenService.verifyAndExtractUserId(token)).contains(42L);
    }

    @Test
    void rejectsTamperedToken() {
        String token = tokenService.createToken(42L);
        String tampered = token.substring(0, token.length() - 2) + "xx";
        assertThat(tokenService.verifyAndExtractUserId(tampered)).isEmpty();
    }
}
