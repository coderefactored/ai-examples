package hotel;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.ollama.OllamaChatModel;
import dev.langchain4j.model.ollama.OllamaStreamingChatModel;
import java.time.Duration;

/** The only class that knows which model we use. */
class Models {

  static final String URL = "http://localhost:11434";

  /** Qwen 3: a small local model that can call tools. */
  static ChatModel text() {
    return OllamaChatModel.builder()
        .baseUrl(URL)
        .modelName("qwen3:4b-instruct")
        .temperature(0.0)
        .timeout(Duration.ofMinutes(5))
        .build();
  }

  /** Gemma 3: a small local model that can look at pictures. */
  static ChatModel vision() {
    return OllamaChatModel.builder()
        .baseUrl(URL)
        .modelName("gemma3:4b")
        .temperature(0.0)
        .timeout(Duration.ofMinutes(5))
        .build();
  }

  static OllamaStreamingChatModel streaming() {
    return OllamaStreamingChatModel.builder()
        .baseUrl(URL)
        .modelName("qwen3:4b-instruct")
        .timeout(Duration.ofMinutes(5))
        .build();
  }
}
