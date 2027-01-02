package hotel;

import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.SystemMessage;

/** The high level: you write an interface, LangChain4j generates the implementation at runtime. */
public class S02_AiService {

  interface Assistant {

    @SystemMessage("""
        You work at the front desk of Hotel Seaview.
        Answer in one or two short sentences.""")
    String chat(String message);
  }

  public static void main(String[] args) {
    Assistant assistant = AiServices.create(Assistant.class, Models.text());

    System.out.println(assistant.chat("Hi! What can I do in the evening?"));
    System.out.println(assistant.getClass());
  }
}
