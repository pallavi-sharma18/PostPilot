package com.flourish.postpilot.ai_service.agent;

import com.flourish.postpilot.ai_service.dto.ContentPlan;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class PlannerClient {

    private final ChatClient chat;

    public PlannerClient(ChatClient.Builder builder) {
        this.chat = builder
                .defaultSystem("""
                        You are the PLANNER for the PostPilot content studio.
                        Given a TOPIC, produce a plan: a specific non-generic ANGLE, a strong HOOK
                        idea, 3-5 KEY POINTS, and a TONE (e.g. professional, reflective, bold).
                        Return the required JSON only.
                        """)
                .build();
    }

    public ContentPlan plan(String topic) {
        return chat.prompt()
                .user("TOPIC: " + topic)
                .call()
                .entity(ContentPlan.class);
    }
}
