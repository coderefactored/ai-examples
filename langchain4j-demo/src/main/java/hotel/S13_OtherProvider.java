package hotel;

import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.service.AiServices;
import java.time.Duration;

/**
 * The same AI Service with the OpenAI module. Here it talks to Ollama, which understands the OpenAI API.
 * For the OpenAI cloud, remove baseUrl, set a model name of OpenAI and read your key from the environment.
 */
public class S13_OtherProvider {
  public static void main(String[] args) {
    var model = OpenAiChatModel.builder()
        .baseUrl(Models.URL + "/v1")   // http://localhost:11434/v1
        .apiKey("not-used")
        .modelName(Models.TEXT_MODEL)  // qwen3:4b-instruct
        .timeout(Duration.ofMinutes(5))
        .build();

    var mail = AiServices.create(S03_ReturnTypes.Mail.class, model);

    System.out.println(mail.topic("Please cancel my room for next week."));
  }
}
