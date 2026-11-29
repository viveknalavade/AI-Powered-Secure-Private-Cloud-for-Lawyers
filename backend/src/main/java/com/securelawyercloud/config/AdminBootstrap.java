package com.securelawyercloud.config;

import com.securelawyercloud.service.AdminProvisioningService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name="app.admin.bootstrap",havingValue="true")
public class AdminBootstrap implements ApplicationRunner {
    private final AdminProvisioningService service;
    private final String name,email,phone,password;
    public AdminBootstrap(AdminProvisioningService service,@Value("${app.admin.name}") String name,
        @Value("${app.admin.email}") String email,@Value("${app.admin.phone}") String phone,
        @Value("${app.admin.password}") String password) {
        this.service=service; this.name=name; this.email=email; this.phone=phone; this.password=password;
    }
    @Override public void run(ApplicationArguments args) { service.provision(name,email,phone,password); }
}
