package com.example.serverreplica2;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping
public class NodeController {

    private final NodeService nodeService;
    private final String nodeId;

    public NodeController(NodeService nodeService, @Value("${node.id}") String nodeId) {
        this.nodeService = nodeService;
        this.nodeId = nodeId;
    }

    @PostMapping("/save")
    public ResponseEntity<?> save(@RequestBody MessageRequest request) {
        if (request == null || request.message() == null || request.message().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Mensagem inválida."));
        }

        if (nodeService.getRole() != NodeRole.PRIMARY) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Este nó não é primário.", "node", nodeId));
        }

        try {
            nodeService.saveAsPrimary(request.message());
            return ResponseEntity.ok(Map.of("status", "saved", "node", nodeId));
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Falha ao persistir mensagem."));
        }
    }

    @PostMapping("/replicate")
    public ResponseEntity<?> replicate(@RequestBody MessageRequest request) {
        if (request == null || request.message() == null || request.message().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Mensagem inválida."));
        }

        try {
            nodeService.saveReplicaCopy(request.message());
            return ResponseEntity.ok(Map.of("status", "replicated", "node", nodeId));
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Falha ao persistir replicação."));
        }
    }

    @PostMapping("/sync")
    public ResponseEntity<?> sync(@RequestBody List<String> messages) {
        try {
            nodeService.sync(messages);
            return ResponseEntity.ok(Map.of("status", "synced", "count", messages == null ? 0 : messages.size(), "node", nodeId));
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Falha ao sincronizar."));
        }
    }

    @PostMapping("/become-primary")
    public ResponseEntity<?> becomePrimary() {
        nodeService.becomePrimary();
        return ResponseEntity.ok(Map.of("status", "ok", "role", nodeService.getRole().name(), "node", nodeId));
    }

    @PostMapping("/become-replica")
    public ResponseEntity<?> becomeReplica() {
        nodeService.becomeReplica();
        return ResponseEntity.ok(Map.of("status", "ok", "role", nodeService.getRole().name(), "node", nodeId));
    }

    @GetMapping("/messages")
    public List<String> messages() throws IOException {
        return nodeService.readAll();
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "node", nodeId, "role", nodeService.getRole().name());
    }
}
