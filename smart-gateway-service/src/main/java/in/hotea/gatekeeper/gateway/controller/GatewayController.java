package in.hotea.gatekeeper.gateway.controller;

import in.hotea.gatekeeper.gateway.service.GatewayService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class GatewayController {

    private final GatewayService gatewayService;

    @RequestMapping("/**")
    public ResponseEntity<byte[]> proxy(HttpServletRequest httpServletRequest) {
        return gatewayService.handle(httpServletRequest);
    }

}
