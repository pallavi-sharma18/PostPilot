package com.flourish.postpilot.posts_service.service;

import com.flourish.postpilot.posts_service.auth.UserContextHolder;
import com.flourish.postpilot.posts_service.clients.ConnectionsClient;
import com.flourish.postpilot.posts_service.dto.PersonDto;
import com.flourish.postpilot.posts_service.dto.PostCreateRequestDto;
import com.flourish.postpilot.posts_service.dto.PostDto;
import com.flourish.postpilot.posts_service.entity.Post;
import com.flourish.postpilot.posts_service.event.PostCreatedEvent;
import com.flourish.postpilot.posts_service.exception.ResourceNotFoundException;
import com.flourish.postpilot.posts_service.repository.PostsRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PostsService {

    private final PostsRepository postsRepository;
    private final ModelMapper modelMapper;
    private final ConnectionsClient connectionsClient;

    private final KafkaTemplate<Long, PostCreatedEvent> kafkaTemplate;

    public PostDto createPost(PostCreateRequestDto postDto) {
        Long userId = UserContextHolder.getCurrentUserId();
        Post post = modelMapper.map(postDto,Post.class);
        post.setUserId(userId);

        Post savedPost = postsRepository.save(post);

        PostCreatedEvent postCreatedEvent = PostCreatedEvent.builder()
                .postId(savedPost.getId())
                .creatorId(userId)
                .content(savedPost.getContent())
                .build();

        kafkaTemplate.send("post-created-topic",postCreatedEvent);
        return modelMapper.map(savedPost,PostDto.class);

    }

    public PostDto getPostById(Long postId) {
        log.debug("Retrieving post with id : {}",postId);
        Post post =  postsRepository.findById(postId).orElseThrow(
                () -> new ResourceNotFoundException("Post not found with id: "+postId)
        );

        return modelMapper.map(post,PostDto.class);

    }


    public List<PostDto> getAllPostsOfUser(Long userId) {
        List<Post> posts = postsRepository.findByUserId(userId);

        return posts.stream()
                .map((element) -> modelMapper.map(element,PostDto.class))
                .collect(Collectors.toList());
    }

    /** Paginated list of all posts. Used internally (e.g. for the AI RAG backfill). */
    public List<PostDto> getAllPosts(int page, int size) {
        return postsRepository.findAll(PageRequest.of(page, size))
                .stream()
                .map((element) -> modelMapper.map(element, PostDto.class))
                .collect(Collectors.toList());
    }
}
