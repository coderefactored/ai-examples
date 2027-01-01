package com.example.shop;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.session.DefaultSessionService;
import org.springframework.ai.session.InMemorySessionRepository;

/** Each session keeps its own messages, and compaction limits what is sent. */
class SessionTest {

    final List<Integer> sent = new ArrayList<>();
    final List<List<String>> texts = new ArrayList<>();

    final ChatModel fake = prompt -> {
        sent.add(prompt.getInstructions().size());
        texts.add(prompt.getInstructions().stream().map(Message::getText).toList());
        return new ChatResponse(List.of(new Generation(new AssistantMessage("ok"))));
    };

    final ChatController controller = new ChatController(ChatClient.builder(fake),
            DefaultSessionService.builder()
                    .sessionRepository(InMemorySessionRepository.builder().build())
                    .build());

    @Test
    void sendsEarlierMessagesOfTheSameSessionOnly() {
        controller.chat("42", "Hi, my name is Asha");
        controller.chat("42", "What is my name?");
        controller.chat("77", "What is my name?");

        assertThat(sent).containsExactly(1, 3, 1);
    }

    @Test
    void sendsFewerMessagesAfterCompaction() {
        for (int i = 1; i <= 25; i++) {
            controller.chat("42", "message " + i);
        }
        System.out.println("Messages sent per call: " + sent);

        assertThat(sent.stream().mapToInt(Integer::intValue).max().getAsInt())
                .isGreaterThan(sent.getLast());
    }

    @Test
    void neverSendsTheTextOfAnotherSession() {
        controller.chat("42", "My name is Asha");
        controller.chat("77", "My name is Ben");
        controller.chat("42", "What is my name?");
        controller.chat("77", "What is my name?");

        assertThat(texts.get(2)).containsExactly("My name is Asha", "ok", "What is my name?");
        assertThat(texts.get(3)).containsExactly("My name is Ben", "ok", "What is my name?");
    }
}
