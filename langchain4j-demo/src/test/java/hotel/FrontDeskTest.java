package hotel;

import static org.junit.jupiter.api.Assertions.*;

import dev.langchain4j.guardrail.InputGuardrailException;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.output.OutputParsingException;
import dev.langchain4j.service.tool.policy.ToolApprovalDecision;
import dev.langchain4j.test.mock.MockChatModel;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;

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

  private static S03_ReturnTypes.Mail mailThatAnswers(String text) {
    return AiServices.create(S03_ReturnTypes.Mail.class, MockChatModel.thatResponds(text).thenRepeats());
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
