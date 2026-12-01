package cc.fascinated.monitor.config;

import cc.fascinated.monitor.common.security.AuthUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Provides the password encoder: SHA-256 then BCrypt, so passwords longer than BCrypt's limit still count in full. */
@Configuration
public class PasswordEncoderConfig {

    /**
     * SHA-256 hashes the raw password before BCrypt, so a password longer than BCrypt's 72-byte input
     * limit still counts in full. Hashes written by the earlier two-step encoder still verify, because
     * the stored value is still a plain BCrypt hash of the same SHA-256 hex digest.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new Sha256BcryptPasswordEncoder();
    }

    private static final class Sha256BcryptPasswordEncoder implements PasswordEncoder {
        private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();

        @Override
        public String encode(CharSequence rawPassword) {
            return this.bcrypt.encode(AuthUtils.hash(rawPassword.toString()));
        }

        @Override
        public boolean matches(CharSequence rawPassword, String encodedPassword) {
            return this.bcrypt.matches(AuthUtils.hash(rawPassword.toString()), encodedPassword);
        }
    }
}
