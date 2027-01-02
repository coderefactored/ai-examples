# LangChain4j demo: the hotel front desk

The code from the video "LangChain4j Tutorial for Java Developers | Build Your First AI Assistant" (Code Refactored).

Plain Java, no framework. Each feature is one small class with a `main` method, so you can read and run them one by one.

**This is a demo, not production code.** Read [Limits of the guardrails](#limits-of-the-guardrails) and [Before production](#before-production) before you reuse it.

New to AI? You need basic Java, and nothing else: no machine learning, no Python, no account and no API key.

## What you need

| Tool | Version | Check it with |
|---|---|---|
| Java (JDK) | 17 or newer | `java -version` |
| Maven | 3.6.3 or newer | `mvn -version` |
| [Ollama](https://ollama.com) | a current version | `ollama --version` |

Tested with Java 21, Maven 3.9.11, Ollama 0.40.26 and LangChain4j 1.26.0, on Linux, without a graphics card.

Ollama runs models on your own computer. A 4B model needs several gigabytes of free memory. The download size depends on the model. The memory and the speed also depend on your settings and your hardware: our first answers took a few seconds, and yours can be much faster or slower.

## Start here

1. Get the code and go into the project folder:

       git clone https://github.com/coderefactored/ai-examples.git
       cd ai-examples/langchain4j-demo

2. Run the tests. They need no model and no Ollama, so they show that Java and Maven work:

       mvn test

3. Start Ollama, and download the model (about 2.5 GB, once):

       ollama pull qwen3:4b-instruct

4. Run the first example:

       mvn compile exec:java -Dexec.mainClass=hotel.S01_FirstCall

   After some Maven output, you see one sentence about boutique hotels. The first run takes longer, because Maven downloads the libraries and Ollama loads the model.

On Windows PowerShell, put the option in quotes: `mvn compile exec:java "-Dexec.mainClass=hotel.S01_FirstCall"`

## The examples, in learning order

Run each one with the same command, and change only the class name. Always run it from this folder, because some examples read `docs` and `pictures`.

| Step | Class | You learn | Also needs |
|---|---|---|---|
| 1 | `S01_FirstCall` | Send a prompt to a model: `ChatModel` | |
| 2 | `S02_AiService` | AI service: you write the interface, LangChain4j generates the implementation at runtime | |
| 3 | `S03_ReturnTypes` | A record, an enum and a boolean as the answer, and how to check them | |
| 4 | `S13_OtherProvider` | The same interface with the OpenAI module, pointed at Ollama | module `langchain4j-open-ai` |
| 5 | `S06_Picture` | A receipt goes in, a record comes out | model `gemma3:4b` |
| 6 | `S05_Streaming` | Show the text while the model writes it | |
| 7 | `S04_Memory` | Conversation memory: one shared memory (a data leak) and one memory per guest | |
| 8 | `S07_Tools` | Tool calling: the model asks for a Java method | |
| 9 | `S08_Approval` | Human in the loop: you type `y` or `n` before the tool runs (experimental) | |
| 10 | `S09_Documents` | RAG: answers from your own documents, and "I don't know" | module `langchain4j-easy-rag` (beta) |
| 11 | `S10_Guardrails` | Rules in Java before and after the model (experimental) | |
| 12 | `S11_Agents` | Two agents in a sequential workflow | module `langchain4j-agentic` (beta) |
| 13 | `S12_Everything` | Memory, tools, approval and documents behind one interface. It asks for `y` or `n` too | module `langchain4j-easy-rag` (beta) |

The modules are already in `pom.xml`. Only the second model is an extra download (about 3.4 GB):

    ollama pull gemma3:4b

`Models` is the only class that knows the names of the local models. `S13_OtherProvider` builds its own model, because that is what it shows.

Use `qwen3:4b-instruct`, not `qwen3:4b`. In our runs, the second one wrote its long "thinking" text into the answer, and then the enum in `S03_ReturnTypes` could not be read.

The answers can be different on your computer, and also from one run to the next.

## The tests

`mvn test` runs 11 tests with `MockChatModel`, which gives fixed answers. They check our Java code and the wiring, not how good a real model is.

| Topic | What is tested |
|---|---|
| Tools | the booking is found with the number that the model asked for |
| Approval | the tool runs after a yes, and never before it; it does not run after a no |
| Memory | the messages of one guest are never sent with the messages of another guest |
| Structured output | a valid answer, an answer that is not JSON, a wrong date, and a missing field |
| Guardrails | a card number is blocked before the model is called, and examples of what both rules miss |

## Limits of the guardrails

The two rules in `S10_Guardrails` show how a guardrail works. They are not security controls.

- `NoCardNumbers` is one pattern for 16 digits in groups of four. It misses other formats, for example cards with 15 digits (there is a test that shows this), and it can block a harmless 16-digit number.
- It does not look for names, addresses, passwords or any other personal data.
- `NoPrices` only looks for `$`, `€`, `£`, "euro" and "EUR". "120 dollars" passes.
- A real application needs stronger validation, authorization, privacy controls, and logs that don't store sensitive data. Guardrails help, but they can't guarantee security.

## Before production

- **Approval is not a login.** It stops one tool until somebody says yes. It does not replace authentication, authorization or data protection. Check in your Java code that this guest may see or cancel this booking.
- **Approval does not control the text.** After a no, the model can still invent a reason. We saw it in `S12_Everything`. If the text matters, write it in Java.
- **The guest ID is a fixed text here.** Take it from the login, never from the request.
- **RAG reduces wrong answers, but it does not remove them.** In `S09_Documents`, the same question gets a made-up "no" without the extra rule, and "I don't know" with it.
- **Check structured answers.** A record can have the right types and the wrong values.

## The data

All guests, bookings, e-mails and the receipt are invented. The card numbers are public test numbers, and the "API key" in `S13_OtherProvider` is the text `not-used`.
