package hotel;

import static org.junit.jupiter.api.Assertions.*;

import dev.langchain4j.data.message.ImageContent;
import dev.langchain4j.guardrail.InputGuardrailException;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.output.OutputParsingException;
import dev.langchain4j.service.tool.policy.ToolApprovalDecision;
import dev.langchain4j.test.mock.MockChatModel;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** No network and no tokens: a mock model gives fixed answers. */
class FrontDeskTest {

  static final LocalDate TODAY = LocalDate.of(2027, 1, 2);

  // ---- tools

  @Test
  void findsTheBooking() {
    var model = MockChatModel.thatCallsTool("findBooking", Map.of("number", 4711))
        .thenResponds("You have room 12.");
    var assistant = AiServices.builder(S07_Tools.Assistant.class)
        .chatModel(model).tools(new Bookings()).build();

    var result = assistant.chat("Which room do I have?");

    assertEquals("You have room 12.", result.content());
    assertTrue(result.toolExecutions().get(0).result().contains("room 12"));
  }

  // ---- approval

  @Test
  void runsTheToolAfterApproval() {
    var bookings = new Bookings();
    var assistant = cancelDesk(bookings);

    var question = assistant.chat("Cancel 4712.");
    assertTrue(bookings.exists(4712), "nothing may run before the answer");
    var result = assistant.resume(
        question.toolApprovalRequest().decide(call -> ToolApprovalDecision.approve()));

    assertFalse(bookings.exists(4712));
    assertEquals("Done.", result.content());
  }

  @Test
  void runsNothingWhenApprovalIsDenied() {
    var bookings = new Bookings();
    var assistant = cancelDesk(bookings);

    var question = assistant.chat("Cancel 4712.");
    assertNotNull(question.toolApprovalRequest());
    assistant.resume(
        question.toolApprovalRequest().decide(call -> ToolApprovalDecision.reject("No.")));

    assertTrue(bookings.exists(4712));
  }

  private static S08_Approval.Assistant cancelDesk(Bookings bookings) {
    // The mock says "Done." in both cases. Only the booking shows what really happened.
    var model = MockChatModel.thatCallsTool("cancelBooking", Map.of("number", 4712))
        .thenResponds("Done.");
    return AiServices.builder(S08_Approval.Assistant.class)
        .chatModel(model).tools(new Cancellations(bookings))
        .chatMemory(MessageWindowChatMemory.withMaxMessages(20)).build();
  }

  // ---- memory

  @Test
  void keepsTheMemoryOfEachGuestApart() {
    var model = MockChatModel.thatResponds("Hi.").thenRepeats();
    var desk = AiServices.builder(S04_Memory.PerGuest.class)
        .chatModel(model)
        .chatMemoryProvider(id -> MessageWindowChatMemory.withMaxMessages(20))
        .build();

    desk.chat("asha", "My name is Asha.");
    desk.chat("ben", "What is my name?");
    assertFalse(model.lastRequest().messages().toString().contains("Asha"));

    desk.chat("asha", "What is my name?");
    assertTrue(model.lastRequest().messages().toString().contains("My name is Asha."));
  }

  // ---- structured output

  @Test
  void readsAValidEmail() {
    var mail = mailThatAnswers("""
        {"guest":"Asha","arrival":"2027-03-12","nights":3,"people":2,"withDog":true}""");

    var request = mail.read("...", TODAY);

    assertEquals(LocalDate.of(2027, 3, 12), request.arrival());
    assertTrue(S03_ReturnTypes.isPlausible(request, TODAY));
  }

  @Test
  void failsWhenTheAnswerIsNotJson() {
    var mail = mailThatAnswers("Sure! Asha wants a room in March.");

    assertThrows(OutputParsingException.class, () -> mail.read("...", TODAY));
    assertEquals("ask a person", S03_ReturnTypes.handle(mail, "...", TODAY));
  }

  @Test
  void findsWrongValuesInAValidRecord() {
    var mail = mailThatAnswers("""
        {"guest":"Asha","arrival":"2020-03-12","nights":3,"people":2,"withDog":true}""");

    assertEquals(2020, mail.read("...", TODAY).arrival().getYear());  // a fine Java object
    assertEquals("ask a person", S03_ReturnTypes.handle(mail, "...", TODAY));
  }

  @Test
  void aMissingFieldBecomesNull() {
    var mail = mailThatAnswers("""
        {"guest":"Asha","nights":3,"people":2,"withDog":true}""");

    assertNull(mail.read("...", TODAY).arrival());
    assertEquals("ask a person", S03_ReturnTypes.handle(mail, "...", TODAY));
  }

  @Test
  void aNullRecordIsNotPlausible() {
    assertFalse(S03_ReturnTypes.isPlausible(null, TODAY));
  }

  @Test
  void aBlankGuestNameIsNotPlausible() {
    assertFalse(S03_ReturnTypes.isPlausible(request(null, 3, 2), TODAY));
    assertFalse(S03_ReturnTypes.isPlausible(request("  ", 3, 2), TODAY));
  }

  @Test
  void zeroOrNegativeNumbersAreNotPlausible() {
    assertTrue(S03_ReturnTypes.isPlausible(request("Asha", 1, 1), TODAY));
    assertFalse(S03_ReturnTypes.isPlausible(request("Asha", 0, 2), TODAY));
    assertFalse(S03_ReturnTypes.isPlausible(request("Asha", -3, 2), TODAY));
    assertFalse(S03_ReturnTypes.isPlausible(request("Asha", 3, 0), TODAY));
    assertFalse(S03_ReturnTypes.isPlausible(request("Asha", 3, -2), TODAY));
  }

  @Test
  void asksTheModelOnlyOncePerEmail() {
    var model = MockChatModel.thatResponds("no JSON").thenRepeats();
    var mail = AiServices.create(S03_ReturnTypes.Mail.class, model);

    assertEquals("ask a person", S03_ReturnTypes.handle(mail, "...", TODAY));
    assertEquals(1, model.requests().size());
  }

  @Test
  void emptyAnswersGoToAPerson() {
    for (String answer : new String[] {"null", "{}", " "}) {
      assertEquals("ask a person", S03_ReturnTypes.handle(mailThatAnswers(answer), "...", TODAY), answer);
    }
  }

  private static S03_ReturnTypes.RoomRequest request(String guest, int nights, int people) {
    return new S03_ReturnTypes.RoomRequest(guest, TODAY, nights, people, false);
  }

  private static S03_ReturnTypes.Mail mailThatAnswers(String text) {
    return AiServices.create(S03_ReturnTypes.Mail.class, MockChatModel.thatResponds(text).thenRepeats());
  }

  // ---- streaming

  @Test
  void measuresTheTimeToTheFirstText() {
    long start = -5_000_000_000L;  // System.nanoTime() may be negative

    assertEquals("[first text after 0.9 s, complete after 12.8 s]",
        S05_Streaming.timing(start, start + 900_000_000L, start + 12_800_000_000L));
    assertEquals("[no text, complete after 2.0 s]",
        S05_Streaming.timing(start, null, start + 2_000_000_000L));
  }

  // ---- receipt

  @Test
  void readsTheTotalAsAnExactAmount() {
    var model = MockChatModel.thatResponds("""
        {"shop":"HARBOUR CAFE","total":21.50,"currency":"EUR","items":3}""");
    var reader = AiServices.create(S06_Picture.ReceiptReader.class, model);

    var receipt = reader.read("Read this receipt.", ImageContent.from("iVBORw0KGgo=", "image/png"));

    assertEquals(0, new BigDecimal("21.50").compareTo(receipt.total()));
    assertTrue(S06_Picture.isPlausible(receipt));
  }

  @Test
  void findsMissingAndImpossibleReceiptValues() {
    var total = new BigDecimal("21.50");
    assertFalse(S06_Picture.isPlausible(null));
    assertFalse(S06_Picture.isPlausible(new S06_Picture.Receipt(" ", total, "EUR", 3)));
    assertFalse(S06_Picture.isPlausible(new S06_Picture.Receipt("CAFE", null, "EUR", 3)));
    assertFalse(S06_Picture.isPlausible(new S06_Picture.Receipt("CAFE", BigDecimal.ZERO, "EUR", 3)));
    assertFalse(S06_Picture.isPlausible(new S06_Picture.Receipt("CAFE", total, "euros", 3)));
    assertFalse(S06_Picture.isPlausible(new S06_Picture.Receipt("CAFE", total, "EUR", 0)));
  }

  @Test
  void explainsWhatIsWrongWithThePictureFile(@TempDir Path folder) throws IOException {
    assertTrue(S06_Picture.readPng(Path.of("pictures/receipt.png")).length > 0);

    var missing = assertThrows(IOException.class,
        () -> S06_Picture.readPng(folder.resolve("missing.png")));
    assertTrue(missing.getMessage().startsWith("There is no file"));

    Path fake = Files.writeString(folder.resolve("fake.png"), "I am only text");
    var notPng = assertThrows(IOException.class, () -> S06_Picture.readPng(fake));
    assertTrue(notPng.getMessage().startsWith("This is not a PNG file"));
  }

  // ---- model settings

  @Test
  void usesTheDefaultWhenAVariableIsMissingOrEmpty() {
    assertEquals("default", Models.setting(null, "default"));
    assertEquals("default", Models.setting(" ", "default"));
    assertEquals("my-model", Models.setting("my-model", "default"));
  }

  // ---- guardrails

  @Test
  void blocksCardNumbersBeforeTheModel() {
    var model = MockChatModel.thatResponds("never used");
    var assistant = AiServices.create(S10_Guardrails.Assistant.class, model);

    assertThrows(InputGuardrailException.class, () -> assistant.chat("4111 1111 1111 1111"));
    assertTrue(model.requests().isEmpty());
  }

  /** Shows a limit, not a feature: the simple pattern only knows cards with 16 digits. */
  @Test
  void missesACardWithFifteenDigits() {
    var model = MockChatModel.thatResponds("Thank you.");
    var assistant = AiServices.create(S10_Guardrails.Assistant.class, model);

    assistant.chat("3782 822463 10005");  // a public test number, not a real card

    assertEquals(1, model.requests().size());
  }

  /** The same for prices: the pattern knows a few signs, but not the word "dollars". */
  @Test
  void catchesADollarSignButNotTheWord() {
    var sign = MockChatModel.thatResponds("It costs $120.").thenResponds("We will send you an offer.");
    assertEquals("We will send you an offer.",
        AiServices.create(S10_Guardrails.Assistant.class, sign).chat("What does a room cost?"));

    var word = MockChatModel.thatResponds("It costs 120 dollars.");
    assertEquals("It costs 120 dollars.",
        AiServices.create(S10_Guardrails.Assistant.class, word).chat("What does a room cost?"));
  }
}
