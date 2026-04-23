package com.example.assessment.controller;

import com.example.assessment.service.PostLikeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/posts")
public class PostLikeController {

    @Autowired
    private PostLikeService postLikeService;

    // POST /api/posts/{postId}/like
    // Likes a post - adds +20 to virality score
    // Duplicate likes are ignored
    @PostMapping("/{postId}/like")
    public ResponseEntity<?> likePost(@PathVariable Long postId,
                                      @RequestBody Map<String, Object> body) {
        Long userId = Long.valueOf(body.get("userId").toString());
        String result = postLikeService.likePost(postId, userId);
        return ResponseEntity.ok(Map.of("message", result));
    }
}