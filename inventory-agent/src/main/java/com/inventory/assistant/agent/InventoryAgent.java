package com.inventory.assistant.agent;

import com.inventory.assistant.orchestrator.task.Task;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class InventoryAgent {



    private final ChatClient chatClient;

    public InventoryAgent(ChatClient.Builder builder) {
        this.chatClient = builder
                .defaultTools(InventoryTool)
                .build();
    }

    public InventoryResult process(Task task) {

    }
}
