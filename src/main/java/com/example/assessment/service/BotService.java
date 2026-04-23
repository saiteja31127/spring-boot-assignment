package com.example.assessment.service;

import com.example.assessment.entity.Bot;
import com.example.assessment.repository.BotRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

// Handles creating and fetching bots
@Slf4j
@Service
public class BotService {

    @Autowired
    private BotRepository botRepository;

    // Create a new bot and save to database
    public Bot createBot(Bot bot) {
        Bot saved = botRepository.save(bot);
        log.info("Bot created with id={} name={}", saved.getId(), saved.getName());
        return saved;
    }

    // Get a bot by id
    public Bot getBot(Long id) {
        return botRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Bot not found"));
    }

    // Get all bots
    public java.util.List<Bot> getAllBots() {
        return botRepository.findAll();
    }
}