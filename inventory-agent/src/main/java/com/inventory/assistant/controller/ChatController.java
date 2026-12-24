package com.inventory.assistant.controller;

import com.inventory.assistant.orchestrator.AgentOrchestrator;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/")
@RequiredArgsConstructor
public class ChatController {

    private final AgentOrchestrator agentOrchestrator;

    @PostMapping("/chats")
    public String chat(@RequestParam(name = "conversationId") String conversationId, @RequestBody String query) {
        return agentOrchestrator.process(conversationId, query);
    }
}
