package hotel;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.guardrail.InputGuardrail;
import dev.langchain4j.guardrail.InputGuardrailException;
import dev.langchain4j.guardrail.InputGuardrailResult;
import dev.langchain4j.guardrail.OutputGuardrail;
import dev.langchain4j.guardrail.OutputGuardrailResult;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.guardrail.InputGuardrails;
import dev.langchain4j.service.guardrail.OutputGuardrails;

/**
 * Guardrails (experimental): Java code that checks what goes in and what comes out.
 * Both rules are small examples, not security controls: see "Limits of the guardrails" in the README.
 */
public class S10_Guardrails {

  public static class NoCardNumbers implements InputGuardrail {
    @Override
    public InputGuardrailResult validate(UserMessage message) {
      return hasCardNumber(message)
          ? fatal("Please don't send card numbers.")
          : success();
    }

    private static boolean hasCardNumber(UserMessage message) {
      return message.singleText().matches("(?s).*\\d{4}[ -]?\\d{4}[ -]?\\d{4}[ -]?\\d{4}.*");
    }
  }

  public static class NoPrices implements OutputGuardrail {
    @Override
    public OutputGuardrailResult validate(AiMessage answer) {
      System.out.println("   [model] " + answer.text());
      return answer.text().matches("(?s).*([$€£]|euro|EUR).*")
          ? reprompt("The answer names a price",
                "Don't name any price. Say that we send an offer by e-mail.")
          : success();
    }
  }

  interface Assistant {
    @SystemMessage("You work at the front desk of a hotel. Answer in one short sentence.")
    @InputGuardrails(NoCardNumbers.class)
    @OutputGuardrails(NoPrices.class)
    String chat(String message);
  }

  public static void main(String[] args) {
    Assistant assistant = AiServices.create(Assistant.class, Models.text());

    try {
      assistant.chat("My card is 4111 1111 1111 1111, please book a room.");
    } catch (InputGuardrailException e) {
      System.out.println("blocked: " + e.getMessage());
    }

    System.out.println("guest sees: " + assistant.chat(
        "What does a double room cost per night?"));
  }
}
