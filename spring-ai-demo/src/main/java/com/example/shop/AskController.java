package com.example.shop;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
class AskController {

    private final ChatClient chat;
    private final ChatClient shopChat;

    AskController(ChatClient.Builder builder) {
        this.chat = builder.clone().build();
        this.shopChat = builder.clone().defaultSystem("""
                You are a helper for a bicycle shop.
                Answer in one or two short sentences.
                If the question is not about bicycles,
                politely say you can't help with it.
                """).build();
    }

    /** The first call: a question goes in, text comes out. */
    @GetMapping("/ask")
    String ask(@RequestParam String question) {
        return chat.prompt()
                .user(question)
                .call()
                .content();
    }

    /** The same call, with a system message that sets the rules. */
    @GetMapping("/shop")
    String shop(@RequestParam String question) {
        return shopChat.prompt()
                .user(question)
                .call()
                .content();
    }

    /** A template: the values go into the gaps. */
    @GetMapping("/describe")
    String describe(@RequestParam String product, @RequestParam String customer) {
        return shopChat.prompt()
                .user(u -> u
                        .text("Describe a {product} for {customer}.")
                        .param("product", product)
                        .param("customer", customer))
                .call()
                .content();
    }

    /** Streaming: the words arrive while the model is still writing. */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    Flux<String> stream(@RequestParam String question) {
        return chat.prompt()
                .user(question)
                .stream()
                .content();
    }
}
