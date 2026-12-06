package com.bidda.auction.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

class JwtPropertiesTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void rejectsSecretsTooShortForHs256() {
        assertThat(validator.validate(new JwtProperties("too-short", Duration.ofHours(2)))).isNotEmpty();
    }

    @Test
    void acceptsLongSecrets() {
        assertThat(validator.validate(new JwtProperties("x".repeat(32), Duration.ofHours(2)))).isEmpty();
    }
}
