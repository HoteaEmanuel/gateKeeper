package in.hotea.gatekeeper.management.service;


import in.hotea.gatekeeper.management.dto.requestDTO.LoginRequest;
import in.hotea.gatekeeper.management.dto.responseDTO.LoginResponse;
import in.hotea.gatekeeper.management.entity.ManagementUser;
import in.hotea.gatekeeper.management.entity.OrganisationStatus;
import in.hotea.gatekeeper.management.repository.ManagementUserRepository;
import lombok.RequiredArgsConstructor;
import in.hotea.gatekeeper.management.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class AuthenticationService {

    private final ManagementUserRepository managementUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final long expirationInSeconds;

    public AuthenticationService(
            ManagementUserRepository managementUserRepository, PasswordEncoder passwordEncoder, JwtEncoder jwtEncoder,
            @Value("${security.jwt.expiration-seconds}") Long expirationInSeconds
    ) {
        this.managementUserRepository = managementUserRepository;
        this.jwtEncoder = jwtEncoder;
        this.passwordEncoder = passwordEncoder;
        this.expirationInSeconds = expirationInSeconds;
    }


    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest loginRequest) {
        ManagementUser managementUser = managementUserRepository.findUserByUsername(loginRequest.getUsername())
                .orElseThrow(() -> invalidCredentials());


        if (!managementUser.isEnabled() || !this.passwordEncoder.matches(loginRequest.getPassword(),
                managementUser.getPasswordHash())) {
            throw invalidCredentials();
        }

        if (managementUser.getOrganisation() != null && managementUser.getOrganisation()
                .getStatus() != OrganisationStatus.ACTIVE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Organisation is not active");
        }

        Instant issuedAt = Instant.now();
        String role = managementUser.getRole().getName();
        Long organisationId = managementUser.getOrganisation() == null ? null : managementUser.getOrganisation()
                .getId();

        JwtClaimsSet.Builder claims = JwtClaimsSet.builder().issuer("gatekeeper-api-management").issuedAt(issuedAt)
                .expiresAt(issuedAt.plusSeconds(expirationInSeconds)).subject(managementUser.getUsername())
                .claim("role", role);

        if (organisationId != null) {
            claims.claim("organizationId", organisationId);
        }

        JwsHeader jwsHeader = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(jwsHeader, claims.build())).getTokenValue();

        return new LoginResponse(token, "Bearer", expirationInSeconds, role, organisationId);


    }

    private RuntimeException invalidCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
    }
}
