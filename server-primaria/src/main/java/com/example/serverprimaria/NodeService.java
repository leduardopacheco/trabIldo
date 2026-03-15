package com.example.serverprimaria;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.List;

@Service
public class NodeService {

    private final Path databasePath;
    private final List<String> replicationTargets;
    private final RestTemplate restTemplate;
    private volatile NodeRole role;

    public NodeService(@Value("${node.role}") String initialRole,
                       @Value("${node.database-file}") String databaseFile,
                       @Value("${node.replication-targets:}") String targets) throws IOException {
        this.databasePath = Path.of(databaseFile);
        Files.createDirectories(this.databasePath.getParent() == null ? Path.of(".") : this.databasePath.getParent());
        if (!Files.exists(this.databasePath)) {
            Files.createFile(this.databasePath);
        }
        this.replicationTargets = Arrays.stream(targets.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
        this.restTemplate = new RestTemplate();
        this.role = NodeRole.valueOf(initialRole.toUpperCase());
    }

    public NodeRole getRole() {
        return role;
    }

    public synchronized void saveAsPrimary(String message) throws IOException {
        appendLine(message);
        replicate(message);
    }

    public synchronized void saveReplicaCopy(String message) throws IOException {
        appendLine(message);
    }

    public synchronized void sync(List<String> messages) throws IOException {
        Files.write(databasePath, messages == null ? List.of() : messages,
                StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.CREATE);
    }

    public synchronized List<String> readAll() throws IOException {
        return Files.readAllLines(databasePath);
    }

    public void becomePrimary() {
        this.role = NodeRole.PRIMARY;
    }

    public void becomeReplica() {
        this.role = NodeRole.REPLICA;
    }

    private void appendLine(String message) throws IOException {
        Files.writeString(databasePath, message + System.lineSeparator(),
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    private void replicate(String message) {
        for (String target : replicationTargets) {
            try {
                restTemplate.postForEntity(target + "/replicate", new MessageRequest(message), Void.class);
            } catch (Exception ignored) {
                // réplica temporariamente indisponível
            }
        }
    }
}
