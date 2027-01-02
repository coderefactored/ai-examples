package hotel;

import dev.langchain4j.data.message.ImageContent;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.UserMessage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;

/** Not only text: a picture goes in, a record comes out. */
public class S06_Picture {

  record Receipt(String shop, double total, String currency, int items) {}

  interface ReceiptReader {
    Receipt read(@UserMessage String task, @UserMessage ImageContent picture);
  }

  public static void main(String[] args) throws Exception {
    ReceiptReader reader = AiServices.create(ReceiptReader.class, Models.vision());
    byte[] png = Files.readAllBytes(Path.of(args.length > 0 ? args[0] : "pictures/receipt.png"));
    var picture = ImageContent.from(Base64.getEncoder().encodeToString(png), "image/png");

    System.out.println(reader.read("Read this receipt.", picture));
  }
}
