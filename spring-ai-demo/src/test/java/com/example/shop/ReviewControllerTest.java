package com.example.shop;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import com.example.shop.ReviewController.Mood;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import reactor.core.publisher.Flux;

/** No network and no tokens: a fake model gives fixed answers. */
class ReviewControllerTest {

    static final String JSON = """
            {"mood":"MIXED","problems":["late"],"needsReply":true}""";

    static ChatResponse answer(String text) {
        return new ChatResponse(List.of(new Generation(new AssistantMessage(text))));
    }

    @Test
    void turnsTheAnswerIntoARecord() {
        ChatModel fake = prompt -> answer(JSON);

        var review = new ReviewController(ChatClient.builder(fake))
                .read("Nice bike, but it was late.");

        assertThat(review.mood()).isEqualTo(Mood.MIXED);
        assertThat(review.problems()).containsExactly("late");
        assertThat(review.needsReply()).isTrue();
    }

    @Test
    void acceptsCurlyBracesInTheReview() {
        ChatModel fake = prompt -> {
            assertThat(prompt.getContents()).contains("The box says {fragile}");
            return answer(JSON);
        };

        var review = new ReviewController(ChatClient.builder(fake))
                .read("The box says {fragile}");

        assertThat(review).isNotNull();
    }

    @Test
    void asksAgainWhenAFieldIsMissing() {
        var calls = new AtomicInteger();
        ChatModel fake = prompt -> answer(
                calls.incrementAndGet() == 1 ? "{\"mood\":\"MIXED\"}" : JSON);

        var review = new ReviewController(ChatClient.builder(fake)).read("Late.");

        assertThat(calls).hasValue(2);
        assertThat(review.needsReply()).isTrue();
    }

    @Test
    void collectsStreamedJsonIntoARecord() {
        ChatModel fake = new ChatModel() {
            @Override
            public ChatResponse call(Prompt prompt) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Flux<ChatResponse> stream(Prompt prompt) {
                return Flux.just("{\"mood\":\"MIX", "ED\",\"problems\":[\"late\"],", "\"needsReply\":true}")
                        .map(ReviewControllerTest::answer);
            }
        };

        var review = new ReviewController(ChatClient.builder(fake)).readStreamed("Late.");

        assertThat(review.problems()).containsExactly("late");
    }
}
