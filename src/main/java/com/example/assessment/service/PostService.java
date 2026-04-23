package com.example.assessment.service;

import com.example.assessment.entity.Post;
import com.example.assessment.repository.PostRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class PostService {

    @Autowired
    private PostRepository postRepository;

    @Autowired
    private RedisGuardrailService redisGuardrail;

    // Creates a new post and saves to PostgreSQL
    @Transactional
    public Post createPost(Post post) {
        Post saved = postRepository.save(post);
        log.info("Post created with id={}", saved.getId());
        return saved;
    }

    // Gets a post by id from PostgreSQL
    public Post getPost(Long id) {
        return postRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Post not found"));
    }

    // Gets virality score from Redis
    public Long getViralityScore(Long postId) {
        return redisGuardrail.getViralityScore(postId);
    }
}