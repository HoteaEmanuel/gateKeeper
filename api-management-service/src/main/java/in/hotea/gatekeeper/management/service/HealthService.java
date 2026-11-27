package in.hotea.gatekeeper.management.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class HealthService {

    private final JdbcTemplate jdbcTemplate;

    public String getHealth() {
        String databaseStatus = "DOWN";
        try {
            Integer value = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            if (Integer.valueOf(1).equals(value)) {
                databaseStatus = "UP";
            }
        } catch (Exception e) {
            log.error("PostgreSQL health check failed: {}", e.getMessage(), e);
        }

        return databaseStatus;
    }
}
