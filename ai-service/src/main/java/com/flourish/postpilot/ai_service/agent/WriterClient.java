package com.flourish.postpilot.ai_service.agent;

import com.flourish.postpilot.ai_service.tools.ContentStudioTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

/**
 * The agentic writer: it has RAG tools and decides on its own when to call them
 * (Spring AI runs the call -> tool -> result loop automatically).
 */
@Service
public class WriterClient {

    private final ChatClient chat;

    public WriterClient(ChatClient.Builder builder, ContentStudioTools tools) {
        this.chat = builder
                .defaultSystem("""
                        You write posts for a LinkedIn-style professional network.
                        WORKFLOW (use your tools):
                          1) Call searchMyPosts with the topic to learn the user's VOICE.
                          2) Call searchNetworkPosts with the topic to find a fresh, non-duplicate angle.
                          3) Then write ONE post in the user's voice that fits the given plan.
                        No hashtags yet. Be authentic, not salesy. Return only the post text.
                        """)
                .defaultTools(tools)
                .build();
    }

    public String write(String briefOrInstruction) {
        return chat.prompt()
                .user(briefOrInstruction)
                .call()
                .content();
    }
}
