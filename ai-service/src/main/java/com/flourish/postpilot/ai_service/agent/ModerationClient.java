package com.flourish.postpilot.ai_service.agent;

import com.flourish.postpilot.ai_service.dto.ModerationResult;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class ModerationClient {

    private final ChatClient chat;

    public ModerationClient(ChatClient.Builder builder) {
        this.chat = builder
                .defaultSystem("""
                        You are a content safety classifier for a professional network. Decide if
                        the post is safe to publish (no spam, hate, harassment, explicit content).
                        Return the required JSON only.
                        """)
                .build();
    }

    public ModerationResult check(String post) {
        return chat.prompt()
                .user("POST:\n" + post)
                .call()
                .entity(ModerationResult.class);
    }
}
