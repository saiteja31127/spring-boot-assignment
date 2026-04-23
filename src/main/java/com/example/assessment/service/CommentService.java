package com.example.assessment.service;

import com.example.assessment.entity.Comment;
import com.example.assessment.repository.CommentRepository;
import com.example.assessment.repository.PostRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CommentService {

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private PostRepository postRepository;

    @Autowired
    private RedisGuardrailService redisGuardrail;

    @Transactional
    public Comment addComment(Long postId, Comment comment) {

        if (!postRepository.existsById(postId)) {
            throw new RuntimeException("Post not found");
        }

        comment.setPostId(postId);

        boolean isBot = comment.getAuthorType() == Comment.AuthorType.BOT;

        // Vertical cap — max depth 20 (applies to all comments)
        if (!redisGuardrail.isDepthAllowed(comment.getDepthLevel())) {
            throw new GuardrailException(429, "Vertical cap exceeded: depth cannot exceed 20 levels");
        }

        if (isBot) {

            // Cooldown cap — same bot/human pair, 10 min wait
            if (comment.getTargetHumanId() != null &&
                    redisGuardrail.isBotOnCooldown(comment.getAuthorId(), comment.getTargetHumanId())) {
                throw new GuardrailException(429, "Cooldown cap: Bot must wait 10 minutes before interacting again");
            }

            // Horizontal cap — max 100 bot replies per post
            if (!redisGuardrail.tryIncrementBotCount(postId)) {
                throw new GuardrailException(429, "Horizontal cap exceeded: post already has 100 bot replies");
            }
        }

        Comment saved = commentRepository.save(comment);

        if (isBot) {
            redisGuardrail.addBotReplyScore(postId); // +1
            if (comment.getTargetHumanId() != null) {
                redisGuardrail.handleNotification(
                        comment.getTargetHumanId(),
                        "Bot " + comment.getAuthorId() + " replied to your post"
                );
            }
        } else {
            redisGuardrail.addHumanCommentScore(postId); // +50
        }

        return saved;
    }

    public static class GuardrailException extends RuntimeException {

        private final int httpStatus;

        public GuardrailException(int httpStatus, String message) {
            super(message);
            this.httpStatus = httpStatus;
        }

        public int getHttpStatus() {
            return httpStatus;
        }
    }
}