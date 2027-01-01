package com.example.shop;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class TokenController {

    private final ChatClient chat;

    TokenController(ChatClient.Builder builder) {
        this.chat = builder.build();
    }

    /** chatResponse() also tells you how many tokens the call used. */
    @GetMapping("/tokens")
    String tokens(@RequestParam String question) {
        var response = chat.prompt().user(question).call().chatResponse();
        var usage = response.getMetadata().getUsage();
        return response.getResult().getOutput().getText()
                + "\n[model " + response.getMetadata().getModel()
                + ", in " + usage.getPromptTokens()
                + ", out " + usage.getCompletionTokens() + " tokens]";
    }
}
