package com.inventory.assistant.controller;

import com.inventory.assistant.orchestrator.AgentOrchestrator;
import com.inventory.assistant.orchestrator.task.Task;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/")
@RequiredArgsConstructor
public class ChatController {

    private final AgentOrchestrator agentOrchestrator;

    @PostMapping("/chats")
    public Map<String, List<Task>> chat(@RequestBody String query) {
        return agentOrchestrator.process(query);
    }
}
