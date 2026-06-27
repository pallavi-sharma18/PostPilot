package com.flourish.postpilot.ai_service.agent;

import com.flourish.postpilot.ai_service.dto.Critique;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class CriticClient {

    private final ChatClient chat;

    public CriticClient(ChatClient.Builder builder) {
        this.chat = builder
                .defaultSystem("""
                        You are a strict editor for LinkedIn posts. Score the post 0-10 on hook
                        strength, clarity, length, and professionalism, and give one paragraph of
                        concrete feedback. Return the required JSON only.
                        """)
                .build();
    }

    public Critique critique(String draft) {
        return chat.prompt()
                .user("POST:\n" + draft)
                .call()
                .entity(Critique.class);
    }
}
