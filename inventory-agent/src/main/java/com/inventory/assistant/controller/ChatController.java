package com.inventory.assistant.controller;

import com.inventory.assistant.model.InventoryResponse;
import com.inventory.assistant.orchestrator.AgentOrchestrator;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/")
@RequiredArgsConstructor
public class ChatController {

    private final AgentOrchestrator agentOrchestrator;

    @PostMapping("/chats")
    public List<InventoryResponse> chat(@RequestBody String query) {
        return agentOrchestrator.process(query);
    }
}
