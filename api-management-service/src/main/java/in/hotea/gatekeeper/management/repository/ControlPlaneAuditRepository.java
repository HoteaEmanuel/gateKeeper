package in.hotea.gatekeeper.management.repository;


import in.hotea.gatekeeper.management.entity.ControlPlaneAuditRecord;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ControlPlaneAuditRepository extends JpaRepository<ControlPlaneAuditRecord, Long> {
    List<ControlPlaneAuditRecord> findAllByOrganisationIdOrderByCreatedDesc(Long organisationId, Pageable pageable);
}
