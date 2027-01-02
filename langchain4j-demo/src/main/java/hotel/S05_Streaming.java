package hotel;

import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.TokenStream;
import java.util.concurrent.CompletableFuture;

/** Streaming: show the answer while the model is still writing. */
public class S05_Streaming {

  interface Assistant {
    TokenStream chat(String message);
  }

  public static void main(String[] args) {
    Assistant assistant = AiServices.create(Assistant.class, Models.streaming());
    var done = new CompletableFuture<Void>();
    long start = System.nanoTime();
    long[] first = {0};

    assistant.chat("Write a friendly welcome letter for a hotel guest, about 120 words.")
        .onPartialResponse(text -> {
          if (first[0] == 0) first[0] = System.nanoTime();
          System.out.print(text);
        })
        .onCompleteResponse(response -> done.complete(null))
        .onError(done::completeExceptionally)
        .start();

    done.join();
    System.out.printf("%n[first text after %.1f s, complete after %.1f s]%n",
        (first[0] - start) / 1e9, (System.nanoTime() - start) / 1e9);
  }
}
