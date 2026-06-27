package com.flourish.postpilot.ai_service.listener;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Embeds every newly created post into the vector store so the RAG tools have data.
 * The event shape mirrors posts-service's PostCreatedEvent (creatorId, content, postId).
 */
@Component
@Slf4j
public class PostEmbeddingListener {

    private final VectorStore vectorStore;

    public PostEmbeddingListener(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @KafkaListener(topics = "post-created-topic", groupId = "ai-service")
    public void onPostCreated(PostCreatedEvent event) {
        if (event.content() == null || event.content().isBlank()) {
            return;
        }
        log.info("Embedding post {} by author {}", event.postId(), event.creatorId());
        Document doc = new Document(event.content(),
                Map.of("postId", event.postId(), "authorId", event.creatorId()));
        vectorStore.add(List.of(doc));
    }

    /** Must match the fields posts-service serializes onto post-created-topic. */
    public record PostCreatedEvent(Long creatorId, String content, Long postId) {
    }
}
