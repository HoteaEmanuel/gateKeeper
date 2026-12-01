package in.hotea.gatekeeper.gateway.service;

import in.hotea.gatekeeper.gateway.dto.responseDto.GatewayRoute;
import in.hotea.gatekeeper.gateway.exception.GatewayPolicyException;
import in.hotea.gatekeeper.gateway.model.RateLimitResult;
import org.apache.kafka.common.metrics.stats.Rate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Collections;

@Service
public class RateLimitingService {
    private final static int WINDOW_SECONDS = 60;
    private final StringRedisTemplate redisTemplate;
    private final DefaultRedisScript<String> rateLimitScript;

    public RateLimitingService(StringRedisTemplate stringRedisTemplate) {
        this.redisTemplate = stringRedisTemplate;
        this.rateLimitScript = new DefaultRedisScript<String>();
        this.rateLimitScript.setResultType(String.class);

        this.rateLimitScript.setScriptText(
                "local current = redis.call('INCR',KEYS[1])" + "if current == 1 then redis.call('EXPIRE',KEYS[1],ARGV[1]); end;" + "local ttl = redis.call('TTL',KEYS[1]);" + "return toString(current) .. ':' .. toString(ttl);");
    }

    public RateLimitResult check(GatewayRoute route, String clientIp) {
        if (route.getRequestsPerMinute() == null)
            return RateLimitResult.skipped();

        String key = "gateway:rate:" + route.getOrganisationId() + ":" + route.getId() + ":" + clientIp.replace(":",
                "_");

        try {
            String result = redisTemplate.execute(rateLimitScript, Collections.singletonList(key),
                    String.valueOf(WINDOW_SECONDS));

            if (!result.contains(":")) {
                throw unavailable();
            }

            String[] values = result.split(":");

            long current = Long.parseLong(values[0]);

            long ttl = Math.max(Long.parseLong(values[1]), 1);

            long limit = route.getRequestsPerMinute();
            return new RateLimitResult(current <= limit, limit, Math.max(limit - current, 0), ttl);


        } catch (GatewayPolicyException gatewayPolicyException) {
            throw gatewayPolicyException;
        } catch (Exception e) {
            throw unavailable();
        }
    }

    private GatewayPolicyException unavailable() {
        return new GatewayPolicyException(HttpStatus.SERVICE_UNAVAILABLE, "Rate Limiting is temporarily unavailable",
                "POLICY_UNAVAILABLE");
    }


}