package hotel;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

/**
 * Agents (beta module): small AI services that work together.
 * This is a sequential workflow: our code fixes the order, the model does not choose the next step.
 */
public class S11_Agents {

  public interface Writer {
    @UserMessage("Write a reply to this hotel review, in two sentences: {{review}}")
    @Agent(description = "Writes the reply", outputKey = "reply")
    String write(@V("review") String review);
  }

  public interface Translator {
    @UserMessage("Translate this text to {{language}}. Return only the translation: {{reply}}")
    @Agent(description = "Translates it", outputKey = "reply")
    String translate(@V("reply") String reply, @V("language") String language);
  }

  public interface ReplyService {
    @Agent
    String reply(@V("review") String review, @V("language") String language);
  }

  public static void main(String[] args) {
    var model = Models.text();
    Writer writer = AgenticServices.agentBuilder(Writer.class).chatModel(model).build();
    Translator translator = AgenticServices.agentBuilder(Translator.class).chatModel(model).build();

    ReplyService service = AgenticServices.sequenceBuilder(ReplyService.class)
        .subAgents(writer, translator)
        .outputKey("reply")
        .build();

    System.out.println(service.reply("Lovely room, but the breakfast was cold.", "German"));
  }
}
