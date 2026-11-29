package com.securelawyercloud.entity;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class AccountModelTest {
    // Test-only BCrypt fixture. No account is seeded in the application database.
    private static final String HASH = "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";

    @Test
    void normalizesContactAndRejectsMismatchedProfiles() {
        var user = new User(" Client Name ", " Person@Example.com ", "9876543210", HASH, Role.CLIENT);
        assertThat(user.getFullName()).isEqualTo("Client Name");
        assertThat(user.getEmail()).isEqualTo("person@example.com");
        assertThat(user.getId()).isNull();
        assertThatThrownBy(() -> new Lawyer(user, "BAR-001", "Civil Law", 5))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Admin(user)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void preventsPlaintextPasswordsAndInvalidContactDetails() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            var invalid = new User("", "bad-email", "invalid-phone", "plaintext", Role.CLIENT);
            assertThat(validator.validate(invalid)).extracting(v -> v.getPropertyPath().toString())
                .contains("fullName", "email", "phone", "passwordHash");
            assertThat(validator.validate(new User("Client", "client@example.com", "9876543210", HASH, Role.CLIENT)))
                .isEmpty();
        }
    }

    @Test
    void passwordHashIsNeverSerialized() throws Exception {
        var user = new User("Client", "client@example.com", "9876543210", HASH, Role.CLIENT);
        assertThat(new ObjectMapper().writeValueAsString(user)).doesNotContain(HASH, "passwordHash");
    }

    @Test
    void lawyerDefaultsToPendingAndNotAvailable() {
        var user = new User("Lawyer", "lawyer@example.com", "9876543210", HASH, Role.LAWYER);
        var lawyer = new Lawyer(user, "BAR-001", "Civil Law", 5);
        assertThat(lawyer.getVerificationStatus()).isEqualTo(VerificationStatus.PENDING_VERIFICATION);
        assertThat(lawyer.isAvailable()).isFalse();
        assertThat(lawyer.getConsultationType()).isEqualTo(ConsultationType.BOTH);
    }
}
