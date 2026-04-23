package com.example.assessment.controller;

import com.example.assessment.entity.Post;
import com.example.assessment.service.PostService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/posts")
public class PostController {

    @Autowired
    private PostService postService;

    // create a post
    @PostMapping
    public ResponseEntity<?> createPost(@RequestBody Post post) {
        Post saved = postService.createPost(post);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    // get virality score from Redis
    @GetMapping("/{id}/virality")
    public ResponseEntity<?> getViralityScore(@PathVariable Long id) {
        Long score = postService.getViralityScore(id);
        return ResponseEntity.ok(
                java.util.Map.of(
                        "postId", id,
                        "viralityScore", score
                )
        );
    }
}