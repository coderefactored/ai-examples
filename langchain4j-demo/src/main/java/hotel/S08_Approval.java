package hotel;

import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.Result;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.tool.policy.ToolApprovalDecision;
import dev.langchain4j.service.tool.policy.ToolApprovalResponse;
import java.util.Scanner;

/** Tool approval (experimental): a person says yes before a dangerous tool runs. */
public class S08_Approval {

  interface Assistant {
    @SystemMessage("You work at the front desk of a hotel. Answer in one short sentence.")
    Result<String> chat(String message);

    Result<String> resume(ToolApprovalResponse response);
  }

  public static void main(String[] args) {
    var bookings = new Bookings();
    Assistant assistant = AiServices.builder(Assistant.class)
        .chatModel(Models.text())
        .chatMemory(MessageWindowChatMemory.withMaxMessages(20))
        .tools(bookings, new Cancellations(bookings))
        .build();
    var input = new Scanner(System.in);

    Result<String> result = assistant.chat("Please cancel booking 4712.");

    while (result.toolApprovalRequest() != null) {
      result = assistant.resume(result.toolApprovalRequest().decide(call -> {
        System.out.print("Run " + call.toolName() + " " + call.toolArguments() + "? [y/n] ");
        return input.nextLine().equals("y")
            ? ToolApprovalDecision.approve()
            : ToolApprovalDecision.reject("The manager said no.");
      }));
    }

    System.out.println(result.content());
    System.out.println("Booking 4712 still exists: " + bookings.exists(4712));
  }
}
