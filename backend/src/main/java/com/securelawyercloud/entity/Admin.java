package com.securelawyercloud.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "admins")
public class Admin extends AccountProfile {
    protected Admin() { }
    public Admin(User user) { super(user, Role.ADMIN); }
}
