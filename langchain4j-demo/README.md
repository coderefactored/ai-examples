# LangChain4j demo: the hotel front desk

[![langchain4j-demo](https://github.com/coderefactored/ai-examples/actions/workflows/langchain4j-demo.yml/badge.svg?branch=main)](https://github.com/coderefactored/ai-examples/actions/workflows/langchain4j-demo.yml)

The code from the video "LangChain4j Tutorial for Java Developers | Build Your First AI Assistant" (Code Refactored).

Plain Java, no framework. Each feature is one small class with a `main` method, so you can read and run them one by one.

**This is a demo, not production code.** Read [Limits of the guardrails](#limits-of-the-guardrails) and [Before production](#before-production) before you reuse it.

New to AI? You need basic Java, and nothing else: no machine learning, no Python, no account and no API key. To read more about a feature, open the [LangChain4j documentation](https://docs.langchain4j.dev/).

## What you need

| Tool | Version | Check it with |
|---|---|---|
| Java (JDK) | 17 or newer | `java -version` |
| Maven | 3.6.3 or newer | `mvn -version` |
| [Ollama](https://ollama.com) | a current version | `ollama --version` |

Tested with Java 17 and 21, Maven 3.9.11, Ollama 0.40.26 and LangChain4j 1.26.0, on Linux, without a graphics card.

Ollama runs models on your own computer. A 4B model needs several gigabytes of free memory. The download size depends on the model. The memory and the speed also depend on your settings and your hardware: our first answers took a few seconds, and yours can be much faster or slower.

## Start here

1. Get the code and go into the project folder:

       git clone https://github.com/coderefactored/ai-examples.git
       cd ai-examples/langchain4j-demo

   Run every command below in this folder, the one with `pom.xml`.

2. Run the tests. They need no model and no Ollama, so they show that Java and Maven work:

       mvn test

3. Start Ollama, and download the model (about 2.5 GB, once):

       ollama pull qwen3:4b-instruct

4. Run the first example:

       mvn compile exec:java -Dexec.mainClass=hotel.S01_FirstCall

   After some Maven output, you see one sentence about boutique hotels. The first run takes longer, because Maven downloads the libraries and Ollama loads the model.

If something fails, look at [Troubleshooting](#troubleshooting).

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

`Models` is the only class that knows the address and the names of the local models. `S13_OtherProvider` builds its own model with the OpenAI module, because that is what it shows.

`S06_Picture` reads `pictures/receipt.png`. For your own PNG file, add `-Dexec.args=path/to/receipt.png`.

Use `qwen3:4b-instruct`, not `qwen3:4b`. In our runs, the second one wrote its long "thinking" text into the answer, and then the enum in `S03_ReturnTypes` could not be read.

The answers can be different on your computer, and also from one run to the next.

### Small differences from the video

The code was improved after the recording. The ideas and the commands are the same.

- `S06_Picture`: the total is a `BigDecimal`. The video shows `double`.
- `S13_OtherProvider`: the address and the model name come from `Models`. The video shows the default values.
- The video shows 11 tests. Now there are 23.

[CHANGELOG.md](CHANGELOG.md) lists all changes.

## Use another model or address (optional)

You don't need this. Without these environment variables, the examples use the default values.

| Variable | Default | Used for |
|---|---|---|
| `OLLAMA_BASE_URL` | `http://localhost:11434` | the address of Ollama, without `/v1` |
| `OLLAMA_TEXT_MODEL` | `qwen3:4b-instruct` | all examples except the receipt |
| `OLLAMA_VISION_MODEL` | `gemma3:4b` | `S06_Picture` |

Linux and macOS:

    export OLLAMA_TEXT_MODEL=your-model

Windows PowerShell:

    $env:OLLAMA_TEXT_MODEL="your-model"

Download the model first with `ollama pull`. The text model must support tool calling, and the vision model must be able to read pictures. We tested only the default models.

## The tests

`mvn test` runs 23 tests. They need no Ollama, no API key and no model download. Most use `MockChatModel`, which gives fixed answers. They check our Java code and the wiring, not how good a real model is.

GitHub Actions runs `mvn -B clean verify` with Java 17 and Java 21 after each change.

| Topic | What is tested |
|---|---|
| Tools | the booking is found with the number that the model asked for |
| Approval | the tool runs after a yes, and never before it; it does not run after a no |
| Memory | the messages of one guest are never sent with the messages of another guest |
| Structured output | a valid answer, an answer that is not JSON, an empty answer, a missing record or field, a blank name, a wrong date, zero and negative numbers, and only one model call per e-mail |
| Streaming | the time to the first text, also when there is no text |
| Receipt | the exact total, missing and impossible values, a missing file, and a file that is not a PNG |
| Document search | the right document comes first, and a question without an answer still gets sources. The embedding model runs inside Java |
| Model settings | the default is used when a variable is missing or empty |
| Guardrails | a card number is blocked before the model is called, and examples of what both rules miss |

## Limits of the guardrails

The two rules in `S10_Guardrails` are for learning how a guardrail works. They are not production-grade security controls.

- `NoCardNumbers` is one pattern for 16 digits in groups of four. It misses other formats, for example cards with 15 digits (there is a test that shows this), and it can block a harmless 16-digit number.
- It does not look for names, addresses, passwords or any other personal data.
- `NoPrices` only looks for `$`, `€`, `£`, "euro" and "EUR". "120 dollars" passes.
- A real application needs stronger validation, authorization, privacy controls, and logs that don't store sensitive data. Guardrails help, but they can't guarantee security.

## Before production

- **Approval is not a login.** It stops one tool until somebody says yes. It does not replace authentication, authorization or data protection. Check in your Java code that this guest may see or cancel this booking.
- **Approval does not control the text.** After a no, the model can still invent a reason. We saw it in `S12_Everything`. If the text matters, write it in Java.
- **The guest ID is a fixed text here.** Take it from the login, never from the request.
- **RAG reduces made-up answers, but it does not guarantee correct ones.** In `S09_Documents`, the same question gets a made-up "no" without the extra rule, and "I don't know" with it.
- **Sources don't prove an answer.** They are only the texts that are closest to the question. The model can still read them wrong, and a question without an answer gets sources too.
- **Check every answer before an important step**, such as a booking, a payment or a cancellation. A record can have the right types and the wrong values. `isPlausible` finds impossible values, not a name or a total that was read wrong.
- **Don't log every raw answer.** Prompts and answers can contain names, e-mails and other personal data. Decide what you log, remove what you don't need, and limit who can read it and for how long.

## Troubleshooting

| What you see | What to do |
|---|---|
| `java.net.ConnectException` | Ollama is not running, or the address is wrong. Start the Ollama app, or run `ollama serve`. Then open http://localhost:11434 in the browser: it must say "Ollama is running". If you set `OLLAMA_BASE_URL`, check it. |
| `ModelNotFoundException: model '...' not found` | See what you have with `ollama list`, then download the missing model: `ollama pull qwen3:4b-instruct` or `ollama pull gemma3:4b`. |
| Maven: `there is no POM in this directory` | You are in the wrong folder. Go to `ai-examples/langchain4j-demo`. |
| Maven: `release version 17 not supported` | Maven uses an older Java. Check the Java version in `mvn -version`, and set `JAVA_HOME` to a JDK 17 or newer. |
| Maven: `Could not resolve dependencies` | Maven can't download the libraries. Check your internet connection and your company proxy, then run the command again with `-U`. |
| Ollama says that the model needs more memory, or your computer becomes very slow | Close other programs. Stop a model that is still loaded: `ollama ps`, then `ollama stop gemma3:4b`. If that is not enough, try a smaller model with `OLLAMA_TEXT_MODEL`. The answers will probably be worse. |
| A timeout after 5 minutes | The model is too slow on this computer. Try again, because the first call also loads the model, or use a smaller model. |
| `Can't read the picture` | Start the example from this folder, and use a PNG file. |

## The data

All guests, bookings, e-mails and the receipt are invented. The card numbers are public test numbers, and the "API key" in `S13_OtherProvider` is the text `not-used`.
