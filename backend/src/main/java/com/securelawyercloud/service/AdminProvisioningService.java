package com.securelawyercloud.service;

import com.securelawyercloud.entity.*;
import com.securelawyercloud.repository.*;
import jakarta.validation.Validator;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminProvisioningService {
    private final UserRepository users;
    private final AdminRepository admins;
    private final PasswordEncoder encoder;
    private final Validator validator;
    public AdminProvisioningService(UserRepository users,AdminRepository admins,PasswordEncoder encoder,Validator validator) {
        this.users=users; this.admins=admins; this.encoder=encoder; this.validator=validator;
    }
    @Transactional
    public void provision(String name,String email,String phone,String password) {
        AuthService.validateNewPassword(password);
        var user=new User(name,email,phone,encoder.encode(password),Role.ADMIN);
        if(!validator.validate(user).isEmpty()) throw new IllegalStateException("Valid admin name, email, phone and password settings are required");
        var existing=users.findByEmailIgnoreCase(user.getEmail());
        if(existing.isPresent()) {
            if(existing.get().getRole()!=Role.ADMIN || admins.findByUserId(existing.get().getId()).isEmpty())
                throw new IllegalStateException("Admin setup cannot change an existing non-admin account");
            return; // Idempotent. Never reset an existing administrator's credentials.
        }
        users.save(user);
        admins.saveAndFlush(new Admin(user));
    }
}
