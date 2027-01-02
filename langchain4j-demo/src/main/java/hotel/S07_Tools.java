package hotel;

import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.Result;
import dev.langchain4j.service.SystemMessage;

/** Tools: the model asks, your Java code answers. */
public class S07_Tools {

  interface Assistant {
    @SystemMessage("You work at the front desk of a hotel. Answer in one short sentence.")
    Result<String> chat(String message);
  }

  public static void main(String[] args) {
    Assistant assistant = AiServices.builder(Assistant.class)
        .chatModel(Models.text())
        .tools(new Bookings())
        .build();

    Result<String> result = assistant.chat("Hi, which room do I have? My booking number is 4711.");

    System.out.println(result.content());
    System.out.println(result.toolExecutions().size() + " tool call, " + result.tokenUsage());
  }
}
