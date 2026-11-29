package com.securelawyercloud.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.util.Locale;
import java.util.Objects;

@Entity
@Table(name = "users", uniqueConstraints = {
    @UniqueConstraint(name = "uk_users_email", columnNames = "email"),
    @UniqueConstraint(name = "uk_users_id_role", columnNames = {"id", "role"})
})
public class User extends BaseEntity {
    @NotBlank @Size(max = 120)
    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @NotBlank @Email @Size(max = 254)
    @Column(nullable = false, length = 254)
    private String email;

    @NotBlank @Pattern(regexp = "^[6-9][0-9]{9}$")
    @Convert(converter = IndianPhoneConverter.class)
    @Column(nullable = false)
    private String phone;

    // AuthService hashes passwords before constructing this entity.
    @JsonIgnore
    @NotNull @Pattern(regexp = "^\\$2[aby]\\$(0[4-9]|[12][0-9]|3[01])\\$[./A-Za-z0-9]{53}$")
    @Column(name = "password_hash", nullable = false, length = 60)
    private String passwordHash;

    @NotNull @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10, updatable = false)
    private Role role;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "token_version", nullable = false)
    private long tokenVersion;

    protected User() { }

    public User(String fullName, String email, String phone, String passwordHash, Role role) {
        updateContact(fullName, email, phone);
        this.passwordHash = passwordHash;
        this.role = Objects.requireNonNull(role, "Role is required");
    }

    public void updateContact(String fullName, String email, String phone) {
        this.fullName = fullName == null ? null : fullName.strip();
        this.email = email == null ? null : email.strip().toLowerCase(Locale.ROOT);
        this.phone = phone == null ? null : phone.strip();
    }

    public void setActive(boolean active) { this.active = active; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    @JsonIgnore public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }
    public boolean isActive() { return active; }
    public long getTokenVersion() { return tokenVersion; }
    public void revokeTokens() { tokenVersion = Math.addExact(tokenVersion, 1); }
}
