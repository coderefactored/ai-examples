package hotel;

import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.UserMessage;

/** Chat memory: one shared memory is a bug, one memory per guest is right. */
public class S04_Memory {

  interface Shared {
    String chat(String message);
  }

  interface PerGuest {
    String chat(@MemoryId String guestId, @UserMessage String message);
  }

  public static void main(String[] args) {
    var model = Models.text();
    String intro = "Hi, my name is Asha and I am in room 12. Answer briefly.";
    String question = "What is my name, and what is my room? If you don't know, say so. Answer briefly.";

    Shared shared = AiServices.builder(Shared.class)
        .chatModel(model)
        .chatMemory(MessageWindowChatMemory.withMaxMessages(20))
        .build();
    System.out.println("-- one memory for everybody");
    System.out.println("Asha:  " + shared.chat(intro));
    System.out.println("Ben:   " + shared.chat(question));

    PerGuest perGuest = AiServices.builder(PerGuest.class)
        .chatModel(model)
        .chatMemoryProvider(id -> MessageWindowChatMemory.withMaxMessages(20))
        .build();
    System.out.println("-- one memory per guest");
    System.out.println("Asha:  " + perGuest.chat("asha", intro));
    System.out.println("Asha:  " + perGuest.chat("asha", question));
    System.out.println("Ben:   " + perGuest.chat("ben", question));
  }
}
