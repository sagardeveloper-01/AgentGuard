package com.agentguard.capabilities.repository;

import com.agentguard.capabilities.domain.CapabilityCatalogEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CapabilityCatalogRepository extends JpaRepository<CapabilityCatalogEntity, String> {
    Optional<CapabilityCatalogEntity> findByCapabilityName(String capabilityName);
    Optional<CapabilityCatalogEntity> findByResourceTypeAndAction(String resourceType, String action);
}
