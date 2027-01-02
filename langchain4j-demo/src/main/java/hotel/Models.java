package hotel;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.ollama.OllamaChatModel;
import dev.langchain4j.model.ollama.OllamaStreamingChatModel;
import java.time.Duration;

/**
 * The only class that knows which local models we use.
 * The defaults work without any setup. To change them, set the environment variables below.
 */
class Models {

  static final String URL =
      setting(System.getenv("OLLAMA_BASE_URL"), "http://localhost:11434")
          .replaceAll("/+$", "");  // no slash at the end
  static final String TEXT_MODEL =
      setting(System.getenv("OLLAMA_TEXT_MODEL"), "qwen3:4b-instruct");
  static final String VISION_MODEL =
      setting(System.getenv("OLLAMA_VISION_MODEL"), "gemma3:4b");

  /** By default Qwen 3: a small local model that can call tools. */
  static ChatModel text() {
    return OllamaChatModel.builder()
        .baseUrl(URL)
        .modelName(TEXT_MODEL)
        .temperature(0.0)
        .timeout(Duration.ofMinutes(5))
        .build();
  }

  /** By default Gemma 3: a small local model that can look at pictures. */
  static ChatModel vision() {
    return OllamaChatModel.builder()
        .baseUrl(URL)
        .modelName(VISION_MODEL)
        .temperature(0.0)
        .timeout(Duration.ofMinutes(5))
        .build();
  }

  static OllamaStreamingChatModel streaming() {
    return OllamaStreamingChatModel.builder()
        .baseUrl(URL)
        .modelName(TEXT_MODEL)
        .timeout(Duration.ofMinutes(5))
        .build();
  }

  /** An environment variable that is missing or empty means: use the default. */
  static String setting(String value, String defaultValue) {
    return value == null || value.isBlank() ? defaultValue : value.strip();
  }
}
