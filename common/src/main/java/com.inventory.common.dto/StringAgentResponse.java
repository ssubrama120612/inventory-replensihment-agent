package com.inventory.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class StringAgentResponse implements AgentResponse {

    private String message;
}
