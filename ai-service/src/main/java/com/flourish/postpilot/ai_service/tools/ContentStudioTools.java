package com.flourish.postpilot.ai_service.tools;

import com.flourish.postpilot.ai_service.auth.UserContextHolder;
import com.flourish.postpilot.ai_service.dto.PostDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Tools the agentic WriterClient can call autonomously.
 * Read tools do RAG over the vector store; the action tool publishes via posts-service.
 */
@Component
@Slf4j
public class ContentStudioTools {

    private final VectorStore vectorStore;
    private final RestClient postsClient;

    public ContentStudioTools(VectorStore vectorStore, RestClient.Builder builder) {
        this.vectorStore = vectorStore;
        this.postsClient = builder.baseUrl("http://localhost:9010").build();
    }

    @Tool(name = "searchMyPosts",
            description = "Retrieve the current user's own past posts similar to a topic. "
                    + "Use these as STYLE examples to match their voice.")
    public String searchMyPosts(@ToolParam(description = "The topic to match") String topic) {
        Long userId = UserContextHolder.getCurrentUserId();
        log.info("searchMyPosts userId={} topic={}", userId, topic);
        return ragSearch(topic, 3, "authorId == " + userId);
    }

    @Tool(name = "searchNetworkPosts",
            description = "Retrieve recent posts from OTHER users about a topic, to find a fresh "
                    + "angle and see what has already been said.")
    public String searchNetworkPosts(@ToolParam(description = "The topic to match") String topic) {
        Long userId = UserContextHolder.getCurrentUserId();
        log.info("searchNetworkPosts userId={} topic={}", userId, topic);
        return ragSearch(topic, 5, "authorId != " + userId);
    }

    /** Action tool. Called by the orchestrator after moderation + user confirmation. */
    @Tool(name = "publishPost", description = "Publish the final post to the current user's feed.")
    public PostDto publishPost(@ToolParam(description = "Final post text") String content) {
        Long userId = UserContextHolder.getCurrentUserId();
        log.info("publishPost userId={}", userId);
        return postsClient.post()
                .uri("/posts/core")
                .header("X-User-Id", String.valueOf(userId))
                .body(Map.of("content", content))
                .retrieve()
                .body(PostDto.class);
    }

    private String ragSearch(String query, int k, String filter) {
        List<Document> docs = vectorStore.similaritySearch(
                SearchRequest.builder().query(query).topK(k).filterExpression(filter).build());
        if (docs == null || docs.isEmpty()) {
            return "(no relevant posts found)";
        }
        return docs.stream().map(Document::getText).collect(Collectors.joining("\n---\n"));
    }
}
