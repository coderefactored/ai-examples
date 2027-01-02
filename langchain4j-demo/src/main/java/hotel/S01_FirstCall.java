package hotel;

/** The low level: you have a model, and you call it. */
public class S01_FirstCall {
  public static void main(String[] args) {
    var model = Models.text();

    String answer = model.chat("What is a boutique hotel? One sentence.");

    System.out.println(answer);
  }
}
