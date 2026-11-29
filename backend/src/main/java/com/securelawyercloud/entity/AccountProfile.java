package com.securelawyercloud.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import java.util.Objects;

/** Unidirectional, non-cascading relationship: deleting a profile cannot delete its user. */
@MappedSuperclass
public abstract class AccountProfile extends BaseEntity {
    @JsonIgnore
    @NotNull
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true, updatable = false)
    private User user;

    @NotNull @Enumerated(EnumType.STRING)
    @Column(name = "account_role", nullable = false, length = 10, updatable = false)
    private Role accountRole;

    protected AccountProfile() { }

    protected AccountProfile(User user, Role requiredRole) {
        this.user = Objects.requireNonNull(user, "User is required");
        if (user.getRole() != requiredRole) {
            throw new IllegalArgumentException("The user role does not match this profile");
        }
        accountRole = requiredRole;
    }

    @JsonIgnore public User getUser() { return user; }
    public Role getAccountRole() { return accountRole; }
}
