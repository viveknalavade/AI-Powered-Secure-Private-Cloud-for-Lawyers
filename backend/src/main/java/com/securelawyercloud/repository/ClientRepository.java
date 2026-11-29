package com.securelawyercloud.repository;

import com.securelawyercloud.entity.Client;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ClientRepository extends JpaRepository<Client, String> {
    Optional<Client> findByUserId(String userId);
}
