package com.example.assessment.controller;

import com.example.assessment.entity.Comment;
import com.example.assessment.service.CommentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// Handles incoming comment requests
@RestController
@RequestMapping("/api/posts")
public class CommentController {

    @Autowired
    private CommentService commentService;

    // Adds a comment - runs Redis guardrails for BOT comments
    @PostMapping("/{postId}/comments")
    public ResponseEntity<Comment> addComment(
            @PathVariable Long postId,
            @RequestBody Comment comment) {
        Comment saved = commentService.addComment(postId, comment);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }
}