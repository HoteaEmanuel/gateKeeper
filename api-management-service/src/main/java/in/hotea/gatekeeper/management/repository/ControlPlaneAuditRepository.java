package in.hotea.gatekeeper.management.repository;


import in.hotea.gatekeeper.management.entity.ControlPlaneAuditRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ControlPlaneAuditRepository extends JpaRepository<ControlPlaneAuditRecord, Long> {
}
