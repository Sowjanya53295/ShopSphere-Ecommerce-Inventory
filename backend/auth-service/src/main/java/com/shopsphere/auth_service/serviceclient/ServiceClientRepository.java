
package com.shopsphere.auth_service.serviceclient;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ServiceClientRepository
        extends JpaRepository<ServiceClient, Long> {

    Optional<ServiceClient> findByClientId(String clientId);

    boolean existsByClientId(String clientId);
}
