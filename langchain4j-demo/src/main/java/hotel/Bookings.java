package hotel;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Normal Java code. The annotations let a model ask for it. */
public class Bookings {

  // Stands in for a database.
  private final Map<Integer, String> bookings = new ConcurrentHashMap<>(Map.of(
      4711, "Asha Rao, 12 March, 3 nights, room 12",
      4712, "Ben Miller, 20 March, 1 night, room 7"));

  @Tool("Finds a booking by its number")
  String findBooking(@P("the booking number") int number) {
    System.out.println("   [Java] findBooking(" + number + ")");
    return bookings.getOrDefault(number, "There is no booking " + number);
  }

  boolean cancel(int number) {
    return bookings.remove(number) != null;
  }

  boolean exists(int number) {
    return bookings.containsKey(number);
  }
}
