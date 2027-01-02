package hotel;

import dev.langchain4j.data.message.ImageContent;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.output.OutputParsingException;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Base64;

/** Not only text: a picture goes in, a record comes out. This example reads PNG files only. */
public class S06_Picture {

  // BigDecimal, because double can't store every amount of money exactly.
  record Receipt(String shop, BigDecimal total, String currency, int items) {}

  interface ReceiptReader {
    Receipt read(@UserMessage String task, @UserMessage ImageContent picture);
  }

  /** These checks find missing and impossible values. They can't find a total that was read wrong. */
  static boolean isPlausible(Receipt receipt) {
    return receipt != null
        && receipt.shop() != null && !receipt.shop().isBlank()
        && receipt.total() != null && receipt.total().signum() > 0
        && receipt.currency() != null && receipt.currency().matches("[A-Z]{3}")
        && receipt.items() > 0;
  }

  /** Every PNG file starts with the same 8 bytes, so we don't have to trust the file name. */
  static byte[] readPng(Path file) throws IOException {
    if (!Files.isRegularFile(file)) {
      throw new IOException("There is no file " + file.toAbsolutePath());
    }
    byte[] bytes = Files.readAllBytes(file);
    byte[] pngStart = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    if (!Arrays.equals(pngStart, Arrays.copyOf(bytes, pngStart.length))) {
      throw new IOException("This is not a PNG file: " + file.toAbsolutePath());
    }
    return bytes;
  }

  public static void main(String[] args) {
    byte[] png;
    try {
      png = readPng(Path.of(args.length > 0 ? args[0] : "pictures/receipt.png"));
    } catch (IOException e) {
      System.out.println("Can't read the picture. " + e.getMessage());
      return;
    }

    ReceiptReader reader = AiServices.create(ReceiptReader.class, Models.vision());
    var picture = ImageContent.from(Base64.getEncoder().encodeToString(png), "image/png");

    try {
      Receipt receipt = reader.read("Read this receipt.", picture);
      System.out.println(receipt);
      System.out.println(isPlausible(receipt) ? "looks plausible" : "ask a person");
    } catch (OutputParsingException e) {
      System.out.println("ask a person");
    }
  }
}
