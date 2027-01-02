package hotel;

import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.Result;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.tool.policy.ToolApprovalDecision;
import dev.langchain4j.service.tool.policy.ToolApprovalResponse;
import java.util.Scanner;

/** Memory, tools, approval and documents behind one interface. */
public class S12_Everything {

  interface FrontDesk {
    @SystemMessage("You work at the front desk of Hotel Seaview. Answer in one short sentence.")
    Result<String> chat(@MemoryId String guestId, @UserMessage String message);

    Result<String> resume(@MemoryId String guestId, @UserMessage ToolApprovalResponse response);
  }

  public static void main(String[] args) {
    var bookings = new Bookings();
    FrontDesk desk = AiServices.builder(FrontDesk.class)
        .chatModel(Models.text())
        .chatMemoryProvider(id -> MessageWindowChatMemory.withMaxMessages(20))
        .tools(bookings, new Cancellations(bookings))
        .contentRetriever(S09_Documents.hotelDocuments())
        .build();
    var input = new Scanner(System.in);

    for (String message : new String[] {
        "Can I bring my dog, and what does it cost?",
        "Which room do I have? My booking number is 4711.",
        "Please cancel my booking 4711."}) {
      System.out.println("guest> " + message);
      Result<String> result = desk.chat("asha", message);
      while (result.toolApprovalRequest() != null) {
        result = desk.resume("asha", result.toolApprovalRequest().decide(call -> {
          System.out.print("   Run " + call.toolName() + " " + call.toolArguments() + "? [y/n] ");
          return input.nextLine().equals("y")
              ? ToolApprovalDecision.approve()
              : ToolApprovalDecision.reject("The manager said no.");
        }));
      }
      System.out.println("desk>  " + result.content());
    }
  }
}
