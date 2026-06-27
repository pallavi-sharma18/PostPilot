package com.flourish.postpilot.ai_service.agent;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class FormatterClient {

    private final ChatClient chat;

    public FormatterClient(ChatClient.Builder builder) {
        this.chat = builder
                .defaultSystem("""
                        Add a strong one-line hook at the top and 2-3 relevant hashtags at the
                        bottom. Return ONLY the final, ready-to-publish post text.
                        """)
                .build();
    }

    public String format(String draft) {
        return chat.prompt()
                .user(draft)
                .call()
                .content();
    }
}
