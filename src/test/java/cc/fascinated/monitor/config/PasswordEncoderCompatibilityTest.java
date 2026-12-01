package cc.fascinated.monitor.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordEncoderCompatibilityTest {
	private static final String PASSWORD = "correct horse battery staple";
	/** BCrypt of the lowercase hex SHA-256 of {@link #PASSWORD}, as stored by the first deployed version. */
	private static final String STORED_HASH = "$2a$10$exA7ElreQj6RhPq03XmnS.8RjPHw2FeHYSAlZD.cA8PiDGZgeeYLq";

	private final PasswordEncoder encoder = new PasswordEncoderConfig().passwordEncoder();

	@Test
	void aHashStoredByAnEarlierVersionStillMatches() {
		assertThat(this.encoder.matches(PASSWORD, STORED_HASH)).isTrue();
		assertThat(this.encoder.matches(PASSWORD + "x", STORED_HASH)).isFalse();
		assertThat(this.encoder.matches("", STORED_HASH)).isFalse();
	}

	@Test
	void passwordsPastBcryptsInputLimitStillDifferInTheirTail() {
		String base = "a".repeat(80);
		String encoded = this.encoder.encode(base + "1");

		assertThat(this.encoder.matches(base + "1", encoded)).isTrue();
		assertThat(this.encoder.matches(base + "2", encoded)).isFalse();
	}

	@Test
	void everyEncodingIsSaltedYetVerifies() {
		String first = this.encoder.encode(PASSWORD);
		String second = this.encoder.encode(PASSWORD);

		assertThat(first).isNotEqualTo(second);
		assertThat(this.encoder.matches(PASSWORD, first)).isTrue();
		assertThat(this.encoder.matches(PASSWORD, second)).isTrue();
	}
}
