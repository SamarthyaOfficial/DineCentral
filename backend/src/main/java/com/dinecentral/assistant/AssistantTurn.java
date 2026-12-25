package com.dinecentral.assistant;

/** One message of the conversation: role is "user" or "assistant". */
public record AssistantTurn(String role, String content) {
}
