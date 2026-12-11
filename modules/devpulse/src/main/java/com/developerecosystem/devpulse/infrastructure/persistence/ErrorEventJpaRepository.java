package com.developerecosystem.devpulse.infrastructure.persistence;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ErrorEventJpaRepository extends JpaRepository<ErrorEventJpaEntity, UUID> {

    List<ErrorEventJpaEntity> findAllByServiceId(UUID serviceId, Pageable pageable);

    long countByServiceIdIn(Collection<UUID> serviceIds);
}
