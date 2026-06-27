package com.flourish.postpilot.ai_service.service;

import com.flourish.postpilot.ai_service.dto.PostSummary;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * One-time RAG backfill: pulls every existing post from posts-service and embeds it into the
 * vector store, so style/network grounding works immediately (not only for posts created after
 * the Kafka listener started). Idempotent: clears the store first, then reloads.
 */
@Service
@Slf4j
public class RagBackfillService {

    private static final int PAGE_SIZE = 100;

    private final VectorStore vectorStore;
    private final JdbcTemplate jdbcTemplate;
    private final RestClient postsClient;

    public RagBackfillService(VectorStore vectorStore, JdbcTemplate jdbcTemplate,
                              RestClient.Builder builder) {
        this.vectorStore = vectorStore;
        this.jdbcTemplate = jdbcTemplate;
        this.postsClient = builder.baseUrl("http://localhost:9010").build();
    }

    /** Clears the vector store and re-embeds all posts. Returns the number embedded. */
    public int backfill() {
        // Idempotency: wipe existing vectors so re-runs don't duplicate.
        jdbcTemplate.update("DELETE FROM vector_store");

        int total = 0;
        int page = 0;
        while (true) {
            List<PostSummary> posts = fetchPage(page);
            if (posts == null || posts.isEmpty()) {
                break;
            }
            List<Document> docs = posts.stream()
                    .filter(p -> p.content() != null && !p.content().isBlank())
                    .map(p -> new Document(p.content(),
                            Map.of("postId", p.id(), "authorId", p.userId())))
                    .toList();
            if (!docs.isEmpty()) {
                vectorStore.add(docs);   // embeds + stores each document
                total += docs.size();
            }
            log.info("Backfill embedded page {} ({} posts, running total {})", page, docs.size(), total);
            if (posts.size() < PAGE_SIZE) {
                break; // last page
            }
            page++;
        }
        log.info("RAG backfill complete: {} posts embedded", total);
        return total;
    }

    private List<PostSummary> fetchPage(int page) {
        return postsClient.get()
                .uri(uri -> uri.path("/posts/core/all")
                        .queryParam("page", page)
                        .queryParam("size", PAGE_SIZE)
                        .build())
                .retrieve()
                .body(new ParameterizedTypeReference<List<PostSummary>>() {});
    }
}
