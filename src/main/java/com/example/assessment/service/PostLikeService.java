package com.example.assessment.service;

import com.example.assessment.entity.PostLike;
import com.example.assessment.repository.PostLikeRepository;
import com.example.assessment.repository.PostRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class PostLikeService {

    @Autowired
    private PostLikeRepository postLikeRepository;

    @Autowired
    private PostRepository postRepository;

    @Autowired
    private RedisGuardrailService redisGuardrail;

    @Transactional
    public String likePost(Long postId, Long userId) {

        if (!postRepository.existsById(postId)) {
            throw new RuntimeException("Post not found");
        }

        // Duplicate like guard
        if (postLikeRepository.findByPostIdAndUserId(postId, userId).isPresent()) {
            log.debug("Duplicate like ignored: user {} → post {}", userId, postId);
            return "Already liked this post";
        }

        PostLike like = new PostLike();
        like.setPostId(postId);
        like.setUserId(userId);
        postLikeRepository.save(like);

        redisGuardrail.addHumanLikeScore(postId); // +20
        log.info("User {} liked post {} → virality +20", userId, postId);

        return "Post liked successfully! Virality Score: " + redisGuardrail.getViralityScore(postId);
    }
}