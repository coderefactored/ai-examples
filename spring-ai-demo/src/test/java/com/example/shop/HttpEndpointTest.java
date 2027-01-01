package com.example.shop;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.AssistantMessage.ToolCall;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** The whole application behind its web endpoints, with a fake model instead of a real one. */
@SpringBootTest(properties = "spring.ai.model.chat=none")
@AutoConfigureMockMvc
class HttpEndpointTest {

    @TestConfiguration
    static class FakeModelConfig {
        @Bean
        ChatModel fakeModel() {
            return new FakeModel();
        }
    }

    /** Answers by looking at the question. For an order it asks for the tool first. */
    static class FakeModel implements ChatModel {
        @Override
        public ChatOptions getOptions() {
            return ToolCallingChatOptions.builder().build();
        }

        @Override
        public ChatResponse call(Prompt prompt) {
            if (prompt.getLastUserOrToolResponseMessage() instanceof ToolResponseMessage tool) {
                return ReviewControllerTest.answer(tool.getResponses().getFirst().responseData());
            }
            String question = prompt.getContents();
            if (question.contains("order 1007")) {
                var call = new ToolCall("1", "function", "orderStatus", "{\"orderNumber\":1007}");
                return new ChatResponse(List.of(new Generation(
                        AssistantMessage.builder().content("").toolCalls(List.of(call)).build())));
            }
            return ReviewControllerTest.answer(
                    question.contains("customer review") ? ReviewControllerTest.JSON : "A bike for gravel roads.");
        }
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    Environment settings;

    @Test
    void askReturnsTheText() throws Exception {
        mvc.perform(get("/ask").param("question", "What is a gravel bike?"))
                .andExpect(status().isOk())
                .andExpect(content().string("A bike for gravel roads."));
    }

    @Test
    void askWithoutAQuestionIsABadRequest() throws Exception {
        mvc.perform(get("/ask")).andExpect(status().isBadRequest());
    }

    @Test
    void reviewsReturnsJson() throws Exception {
        mvc.perform(post("/reviews").contentType(MediaType.TEXT_PLAIN).content("Nice bike, but it was late."))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mood").value("MIXED"))
                .andExpect(jsonPath("$.problems[0]").value("late"))
                .andExpect(jsonPath("$.needsReply").value(true));
    }

    @Test
    void ordersRunsTheJavaMethod() throws Exception {
        String answer = mvc.perform(get("/orders").param("question", "Where is my order 1007?"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(answer).contains("Order 1007 was shipped");
    }

    @Test
    void listensOnThisComputerOnly() {
        assertThat(settings.getProperty("server.address")).isEqualTo("127.0.0.1");
    }
}
