package com.example.assessment.controller;

import com.example.assessment.entity.Bot;
import com.example.assessment.service.BotService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bots")
public class BotController {

    @Autowired
    private BotService botService;

    // Create a new bot
    @PostMapping
    public ResponseEntity<Bot> createBot(@RequestBody Bot bot) {
        Bot saved = botService.createBot(bot);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    // Get all bots
    @GetMapping
    public ResponseEntity<?> getAllBots() {
        return ResponseEntity.ok(botService.getAllBots());
    }

    // Get bot by id
    @GetMapping("/{id}")
    public ResponseEntity<Bot> getBot(@PathVariable Long id) {
        return ResponseEntity.ok(botService.getBot(id));
    }
}