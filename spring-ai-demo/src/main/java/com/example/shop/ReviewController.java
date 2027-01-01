package com.example.shop;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ReviewController {

    enum Mood { HAPPY, MIXED, UNHAPPY }

    record Review(Mood mood, List<String> problems, boolean needsReply) {}

    private final ChatClient chat;

    ReviewController(ChatClient.Builder builder) {
        this.chat = builder.build();
    }

    /**
     * Structured output: free text goes in, a Java record comes out.
     * The schema guarantees the shape of the answer, not that the answer is right.
     */
    @PostMapping("/reviews")
    Review read(@RequestBody String text) {
        return chat.prompt()
                .user(u -> u
                        .text("Read this customer review: {review}")
                        .param("review", text))
                .call()
                .entity(Review.class, spec -> spec
                        .useProviderStructuredOutput()
                        .validateSchema());
    }

    /** Streamed JSON: collect all the pieces first, then turn them into a record. */
    @PostMapping("/reviews/streamed")
    Review readStreamed(@RequestBody String text) {
        var converter = new BeanOutputConverter<>(Review.class);
        String json = chat.prompt()
                .user(u -> u
                        .text("Read this customer review: {review}\n{format}")
                        .param("review", text)
                        .param("format", converter.getFormat()))
                .stream()
                .content()
                .collect(Collectors.joining())
                .block();
        return converter.convert(json);
    }
}
