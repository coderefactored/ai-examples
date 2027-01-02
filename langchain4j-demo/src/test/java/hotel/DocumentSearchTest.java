package hotel;

import static org.junit.jupiter.api.Assertions.*;

import dev.langchain4j.rag.content.Content;
import dev.langchain4j.rag.query.Query;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Tests only the search step of RAG. The small embedding model runs inside Java,
 * so this needs no Ollama and no network, and gives the same result each time.
 */
class DocumentSearchTest {

  @Test
  void findsTheRightDocumentFirst() {
    var search = S09_Documents.hotelDocuments();

    assertEquals("pets.txt", bestFile(search.retrieve(Query.from("Can I bring my dog?"))));
    assertEquals("parking.txt", bestFile(search.retrieve(Query.from("Where can I leave my car?"))));
    assertEquals("breakfast.txt", bestFile(search.retrieve(Query.from("When can I eat in the morning?"))));
  }

  /** Found sources are only the closest texts. They don't prove that the answer is in them. */
  @Test
  void returnsSourcesEvenWhenNoDocumentHasTheAnswer() {
    var sources = S09_Documents.hotelDocuments()
        .retrieve(Query.from("Does the hotel have a swimming pool?"));

    assertFalse(sources.isEmpty());
    assertTrue(sources.stream().noneMatch(s -> s.textSegment().text().contains("pool")));
  }

  private static String bestFile(List<Content> contents) {
    return contents.get(0).textSegment().metadata().getString("file_name");
  }
}
