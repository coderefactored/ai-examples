package com.example.shop;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.session.compaction.TurnCountTrigger;
import org.springframework.ai.session.compaction.WindowCompactionStrategy;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ChatController {

    private final ChatClient chat;

    ChatController(ChatClient.Builder builder, SessionService sessions) {
        this.chat = builder
                .defaultAdvisors(SessionAdvisors.builder(sessions)
                        .compaction(new TurnCountTrigger(20),
                                WindowCompactionStrategy.builder().lastTurns(10).build())
                        .build())
                .build();
    }

    /** Memory: earlier messages with the same id are sent along with the new one. */
    @GetMapping("/chat/{id}")
    String chat(@PathVariable String id, @RequestParam String message) {
        return chat.prompt()
                .user(message)
                .advisors(SessionAdvisors.session(id))
                .call()
                .content();
    }
}
