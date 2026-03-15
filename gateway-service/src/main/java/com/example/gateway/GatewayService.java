package com.example.gateway;

import jakarta.annotation.PostConstruct;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class GatewayService {

    private final RestTemplate restTemplate;
    private final List<NodeInfo> nodes = List.of(
            new NodeInfo("server-primaria", "http://localhost:8081", 3),
            new NodeInfo("server-replica1", "http://localhost:8082", 1),
            new NodeInfo("server-replica2", "http://localhost:8083", 2)
    );

    private final AtomicReference<String> currentPrimary = new AtomicReference<>("server-primaria");

    public GatewayService(RestTemplateBuilder restTemplateBuilder) {
        this.restTemplate = restTemplateBuilder
                .setConnectTimeout(Duration.ofMillis(700))
                .setReadTimeout(Duration.ofMillis(700))
                .build();
    }

    @PostConstruct
    public void init() {
        reconcileCluster();
    }

    @Scheduled(fixedDelay = 3000)
    public void heartbeat() {
        reconcileCluster();
    }

    public String getCurrentPrimary() {
        return currentPrimary.get();
    }

    public void routeSave(String message) {
        NodeInfo primary = resolveCurrentPrimaryNode();
        try {
            restTemplate.postForEntity(primary.baseUrl() + "/save", new MessageRequest(message), String.class);
        } catch (Exception e) {
            reconcileCluster();
            NodeInfo newPrimary = resolveCurrentPrimaryNode();
            restTemplate.postForEntity(newPrimary.baseUrl() + "/save", new MessageRequest(message), String.class);
        }
    }

    public synchronized void reconcileCluster() {
        NodeInfo healthyCurrent = isHealthy(resolveCurrentPrimaryNode()) ? resolveCurrentPrimaryNode() : null;
        if (healthyCurrent == null) {
            NodeInfo elected = electPrimary();
            if (elected != null) {
                currentPrimary.set(elected.id());
            }
        }

        NodeInfo activePrimary = resolveCurrentPrimaryNode();
        if (!isHealthy(activePrimary)) {
            return;
        }

        setRoles(activePrimary);
        syncReplicas(activePrimary);
    }

    private NodeInfo electPrimary() {
        return nodes.stream()
                .filter(this::isHealthy)
                .min(Comparator.comparingInt(NodeInfo::priority))
                .orElse(null);
    }

    private void setRoles(NodeInfo activePrimary) {
        for (NodeInfo node : nodes) {
            try {
                String endpoint = node.id().equals(activePrimary.id()) ? "/become-primary" : "/become-replica";
                restTemplate.postForEntity(node.baseUrl() + endpoint, null, Void.class);
            } catch (Exception ignored) {
            }
        }
    }

    private void syncReplicas(NodeInfo primary) {
        try {
            String[] messages = restTemplate.getForObject(primary.baseUrl() + "/messages", String[].class);
            List<String> payload = messages == null ? List.of() : List.of(messages);
            for (NodeInfo node : nodes) {
                if (!node.id().equals(primary.id()) && isHealthy(node)) {
                    try {
                        restTemplate.postForEntity(node.baseUrl() + "/sync", payload, Void.class);
                    } catch (Exception ignored) {
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private NodeInfo resolveCurrentPrimaryNode() {
        return nodes.stream()
                .filter(n -> n.id().equals(currentPrimary.get()))
                .findFirst()
                .orElse(nodes.get(0));
    }

    private boolean isHealthy(NodeInfo node) {
        try {
            ResponseEntity<String> response = restTemplate.getForEntity(node.baseUrl() + "/health", String.class);
            return response.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            return false;
        }
    }
}
