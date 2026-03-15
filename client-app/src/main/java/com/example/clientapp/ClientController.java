package com.example.clientapp;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class ClientController {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${gateway.url}")
    private String gatewayUrl;

    @Value("${node.primaria.url}")
    private String primariaUrl;

    @Value("${node.replica1.url}")
    private String replica1Url;

    @Value("${node.replica2.url}")
    private String replica2Url;

    @PostMapping("/send")
    public ResponseEntity<?> send(@RequestBody MessageRequest request) {
        if (request == null || request.message() == null || request.message().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Mensagem inválida."));
        }
        Object response = restTemplate.postForObject(gatewayUrl + "/send", request, Object.class);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/gateway-health")
    public ResponseEntity<?> gatewayHealth() {
        return ResponseEntity.ok(fetchHealth(gatewayUrl));
    }

    @GetMapping("/cluster-health")
    public ResponseEntity<?> clusterHealth() {
        return ResponseEntity.ok(Map.of(
                "gateway", fetchHealth(gatewayUrl),
                "serverPrimaria", fetchHealth(primariaUrl),
                "serverReplica1", fetchHealth(replica1Url),
                "serverReplica2", fetchHealth(replica2Url)
        ));
    }

    private Object fetchHealth(String baseUrl) {
        try {
            return restTemplate.getForObject(baseUrl + "/health", Object.class);
        } catch (Exception e) {
            return Map.of("status", "DOWN", "error", e.getClass().getSimpleName());
        }
    }
}
