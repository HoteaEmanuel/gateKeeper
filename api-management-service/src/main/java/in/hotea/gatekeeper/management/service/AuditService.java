package in.hotea.gatekeeper.management.service;


import in.hotea.gatekeeper.management.entity.*;
import in.hotea.gatekeeper.management.exception.ApiException;
import in.hotea.gatekeeper.management.repository.ControlPlaneAuditRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.regex.Pattern;

@Slf4j
@Service
public class AuditService {
    private static final Pattern CORRELATION_ID = Pattern.compile("[A-Za-z0-9._-]{1,64}");

    private final ControlPlaneAuditRepository controlPlaneAuditRepository;
    /** Failure records must survive the rollback of the operation that failed, so they get their own transaction. */
    private final TransactionTemplate newTransaction;

    public AuditService(ControlPlaneAuditRepository controlPlaneAuditRepository,
                        PlatformTransactionManager transactionManager) {
        this.controlPlaneAuditRepository = controlPlaneAuditRepository;
        this.newTransaction = new TransactionTemplate(transactionManager);
        this.newTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /** Joins the caller's transaction, so a success record is committed (or rolled back) with the change itself. */
    public void record(
            Organisation organisation, AuditAction action, AuditResourceType resourceType, String resourceId,
            long startedAt,
            AuditResult auditResult,
            String details
    ) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        String actor = authentication == null ? "system" : authentication.getName();

        ControlPlaneAuditRecord controlPlaneAuditRecord = new ControlPlaneAuditRecord();


        controlPlaneAuditRecord.setOrganisation(organisation);
        controlPlaneAuditRecord.setActor(actor);
        controlPlaneAuditRecord.setAction(action);
        controlPlaneAuditRecord.setResourceType(resourceType);
        controlPlaneAuditRecord.setResourceId(resourceId);
        controlPlaneAuditRecord.setCreated(LocalDateTime.now());

        controlPlaneAuditRecord.setDurationMs((System.nanoTime() - startedAt) / 1000000);
        controlPlaneAuditRecord.setResult(auditResult);
        controlPlaneAuditRecord.setDetails(details);
        controlPlaneAuditRecord.setCorrelationId(getCorrelationId());
        controlPlaneAuditRepository.save(controlPlaneAuditRecord);

    }

    /**
     * Records a failed operation. Written in its own transaction so it is kept when the caller's transaction
     * rolls back. 401/403 failures are recorded as DENIED, everything else as FAILURE. Never throws: losing an
     * audit record must not hide the real error the caller is about to rethrow.
     */
    public void recordFailure(
            Organisation organisation, AuditAction action, AuditResourceType resourceType, String resourceId,
            long startedAt, Exception cause
    ) {
        AuditResult result = AuditResult.FAILURE;
        // Unexpected exceptions can carry SQL, constraint names or other internals, and tenants can read
        // their audit trail: keep only the exception type here and the full error in the log.
        String details = "Unexpected error (" + cause.getClass().getSimpleName() + ")";
        if (!(cause instanceof ApiException)) {
            log.warn("Audited {} {} failed unexpectedly", action, resourceType, cause);
        }
        if (cause instanceof ApiException apiException) {
            HttpStatus status = apiException.getHttpStatus();
            if (status == HttpStatus.UNAUTHORIZED || status == HttpStatus.FORBIDDEN) {
                result = AuditResult.DENIED;
            }
            details = status.value() + " " + apiException.getMessage();
        }

        AuditResult finalResult = result;
        String finalDetails = details;
        try {
            newTransaction.executeWithoutResult(status ->
                    record(organisation, action, resourceType, resourceId, startedAt, finalResult, finalDetails));
        } catch (RuntimeException auditFailure) {
            log.error("Could not record failed {} {} audit entry", action, resourceType, auditFailure);
        }
    }


    private String getCorrelationId() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes)) return null;

        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
        String header = request.getHeader("X-Correlation-ID");

        // The header is client-controlled: accept only a short, safe token (it must also fit the column),
        // otherwise issue a server-side id so the record is still traceable.
        if (header != null && CORRELATION_ID.matcher(header).matches()) {
            return header;
        }
        return UUID.randomUUID().toString();
    }
}
