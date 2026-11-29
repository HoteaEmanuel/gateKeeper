package in.hotea.gatekeeper.gateway.service;

import in.hotea.gatekeeper.gateway.client.ManagementApiClient;
import in.hotea.gatekeeper.gateway.dto.responseDto.GatewayRoute;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class GatewayConfigurationLoader implements ApplicationRunner {

    private final ManagementApiClient managementApiClient;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        refresh();
    }

    public void refresh() {
        List<GatewayRoute> routes = managementApiClient.fetchActiveRoutes();
        if (routes == null) return;
        System.out.println();
        routes.forEach(System.out::println);

    }
}
