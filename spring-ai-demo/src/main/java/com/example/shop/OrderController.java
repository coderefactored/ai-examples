package com.example.shop;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class OrderController {

    static class OrderTools {
        @Tool(description = "Get the status of an order by its number")
        String orderStatus(int orderNumber) {
            System.out.println("TOOL orderStatus(" + orderNumber + ")");
            return "Order " + orderNumber + " was shipped, arrives on Friday";
        }
    }

    private final ChatClient chat;

    OrderController(ChatClient.Builder builder) {
        this.chat = builder.build();
    }

    /** A tool: the model asks, your Java method runs. Needs a model that supports tools. */
    @GetMapping("/orders")
    String order(@RequestParam String question) {
        return chat.prompt()
                .user(question)
                .tools(new OrderTools())
                .call()
                .content();
    }
}
