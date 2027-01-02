package hotel;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

/** A dangerous tool: it only runs after somebody said yes. */
public class Cancellations {

  private final Bookings bookings;

  Cancellations(Bookings bookings) {
    this.bookings = bookings;
  }

  @Tool(description = "Cancels a booking", requiresApproval = true)
  String cancelBooking(@P("the booking number") int number) {
    System.out.println("   [Java] cancelBooking(" + number + ")");
    return bookings.cancel(number) ? "Cancelled" : "There is no booking " + number;
  }
}
