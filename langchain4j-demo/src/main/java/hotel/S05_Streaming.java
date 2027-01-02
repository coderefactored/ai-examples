package hotel;

import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.TokenStream;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;

/** Streaming: show the answer while the model is still writing. */
public class S05_Streaming {

  interface Assistant {
    TokenStream chat(String message);
  }

  /** firstText is null when the model finished without sending any text. */
  static String timing(long start, Long firstText, long end) {
    String first = firstText == null
        ? "no text"
        : String.format(Locale.ROOT, "first text after %.1f s", (firstText - start) / 1e9);
    return String.format(Locale.ROOT, "[%s, complete after %.1f s]", first, (end - start) / 1e9);
  }

  public static void main(String[] args) {
    Assistant assistant = AiServices.create(Assistant.class, Models.streaming());
    var done = new CompletableFuture<Void>();
    long start = System.nanoTime();
    var firstText = new AtomicReference<Long>();

    assistant.chat("Write a friendly welcome letter for a hotel guest, about 120 words.")
        .onPartialResponse(text -> {
          if (!text.isEmpty()) firstText.compareAndSet(null, System.nanoTime());  // only the first time
          System.out.print(text);
        })
        .onCompleteResponse(response -> done.complete(null))
        .onError(done::completeExceptionally)
        .start();

    done.join();
    System.out.println();
    System.out.println(timing(start, firstText.get(), System.nanoTime()));
  }
}
