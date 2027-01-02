package hotel;

import dev.langchain4j.data.document.loader.FileSystemDocumentLoader;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.Result;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;

/** RAG: search in your own documents first, then ask the model. */
public class S09_Documents {

  interface Assistant {
    @SystemMessage("You work at the front desk of a hotel. Answer in one short sentence.")
    Result<String> chat(String message);
  }

  /** The same, with one more rule: admit it when the documents don't help. */
  interface HonestAssistant {
    @SystemMessage("""
        You work at the front desk of a hotel. Answer in one short sentence.
        If the given information doesn't mention it, answer:
        I don't know, I will ask a colleague.""")
    Result<String> chat(String message);
  }

  static EmbeddingStoreContentRetriever hotelDocuments() {
    var documents = FileSystemDocumentLoader.loadDocuments("docs");
    var store = new InMemoryEmbeddingStore<TextSegment>();
    EmbeddingStoreIngestor.ingest(documents, store);
    return EmbeddingStoreContentRetriever.from(store);
  }

  public static void main(String[] args) {
    String question = "Can I bring my dog, and what does it cost?";

    Assistant without = AiServices.create(Assistant.class, Models.text());
    System.out.println("without documents: " + without.chat(question).content());

    Assistant with = AiServices.builder(Assistant.class)
        .chatModel(Models.text())
        .contentRetriever(hotelDocuments())
        .build();
    Result<String> result = with.chat(question);
    System.out.println("with documents:    " + result.content());
    System.out.println("sources: " + result.sources().stream()
        .map(c -> c.textSegment().metadata().getString("file_name")).toList());

    HonestAssistant honest = AiServices.builder(HonestAssistant.class)
        .chatModel(Models.text())
        .contentRetriever(hotelDocuments())
        .build();
    String missing = "Does the hotel have a swimming pool?";
    System.out.println("not in the documents, without the rule: " + with.chat(missing).content());
    System.out.println("not in the documents, with the rule:    " + honest.chat(missing).content());
  }
}
