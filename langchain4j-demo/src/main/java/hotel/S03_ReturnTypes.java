package hotel;

import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import dev.langchain4j.service.output.OutputParsingException;
import java.time.LocalDate;

/** The return type is the instruction: a record, an enum or a boolean. */
public class S03_ReturnTypes {

  record RoomRequest(String guest, LocalDate arrival, int nights, int people, boolean withDog) {}

  enum Topic { NEW_BOOKING, CANCELLATION, COMPLAINT, OTHER }

  interface Mail {

    @UserMessage("Today is {{today}}. Read this e-mail: {{mail}}")
    RoomRequest read(@V("mail") String mail, @V("today") LocalDate today);

    @UserMessage("What is this e-mail about? {{it}}")
    Topic topic(String mail);

    @UserMessage("Does the guest sound angry? {{it}}")
    boolean isAngry(String mail);
  }

  /** A record can have the right types and still be wrong, so check the values. */
  static boolean isPlausible(RoomRequest request, LocalDate today) {
    return request != null
        && request.guest() != null && !request.guest().isBlank()
        && request.arrival() != null && !request.arrival().isBefore(today)
        && request.nights() > 0 && request.people() > 0;
  }

  /** Asks the model once, and sends everything that looks wrong to a person. */
  static String handle(Mail mail, String text, LocalDate today) {
    try {
      RoomRequest request = mail.read(text, today);
      return isPlausible(request, today)
          ? "book " + request
          : "ask a person";
    } catch (OutputParsingException e) {
      return "ask a person";
    }
  }

  public static void main(String[] args) {
    Mail mail = AiServices.create(Mail.class, Models.text());
    String text = """
        Hello, we are two adults and would love to stay three nights from 12 March 2027.
        Our small dog Bruno comes too. Kind regards, Asha Rao""";

    LocalDate today = LocalDate.of(2027, 1, 2);

    System.out.println(handle(mail, text, today));

    // A fine Java object with wrong values. We write it by hand here, but a model can return it too.
    var wrong = new RoomRequest("Asha Rao", LocalDate.of(2020, 3, 12), 0, 2, true);
    System.out.println(wrong + " plausible? " + isPlausible(wrong, today));

    System.out.println(mail.topic(text));
    System.out.println(mail.isAngry("The shower was cold again. Third time this week!"));
  }
}
