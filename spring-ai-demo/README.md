# Spring AI demo: read customer reviews

The code from the video "Spring AI Tutorial for Java Developers | Build Your First AI App" (Code Refactored).

Versions: Java 21 (Spring AI needs 17 or newer), Spring Boot 4.2.1, Spring AI 2.1.1, Maven 3.9 or newer (the Maven Wrapper in this folder brings its own copy).

**This is a demo, not production code. Every endpoint is open, so the application only listens on your own computer. Read [Before production](#before-production) first.**

New to AI? You need basic Java and Spring Boot, and nothing else: no machine learning, no Python, and no paid API key for way 1.

| Name | What it is |
|---|---|
| Spring Boot | builds and runs the Java application |
| Spring AI | the Java framework that connects the application to AI models. It is not a model, and it does not train one |
| `ChatClient` | the Java API that the code uses to talk to a model |
| OpenAI | a provider, with models hosted in the cloud |
| Ollama | software that runs models on your own computer |
| Gemma, Llama, Qwen | the actual AI models |

## Getting Started

**New here? Follow way 1:** do the steps below, then go on with [your first answer](#1-start-here-your-first-answer-without-a-paid-key). It runs on your own computer and needs no paid key. Ways 2 and 3 are for later.

1. Install a Java 21 JDK and Git. Maven is optional, because the Maven Wrapper (`mvnw`) downloads the right version for you. If you want to use your own Maven, it must be 3.9 or newer.

2. Check the versions:

       java -version
       git --version
       mvn -version

   Java must show 21 or newer. Skip the last command if you use the wrapper.

3. Get the code and go into the project folder:

       git clone https://github.com/coderefactored/ai-examples.git
       cd ai-examples/spring-ai-demo

4. Run the tests. They need no model and no key, so they show that Java and Maven work:

   | System | Command |
   |---|---|
   | Linux, macOS | `./mvnw test` |
   | Windows | `.\mvnw.cmd test` |

   The first run needs internet access, because it downloads Maven and the libraries. They are kept in the `.m2` folder in your home directory, so later runs are much faster.

### Commands on Windows, Linux and macOS

The commands in this README are written for Linux and macOS. On Windows, use PowerShell and change these things:

| Linux, macOS | Windows (PowerShell) |
|---|---|
| `./mvnw ...` | `.\mvnw.cmd ...` |
| `-Dspring-boot.run.profiles=compatible` | `"-Dspring-boot.run.profiles=compatible"` (with quotes, or PowerShell splits it at the dot) |
| `curl ...` | `curl.exe ...` |
| a command over several lines, with `\` | the same command on one line, without `\` |
| `export NAME=value` | `$env:NAME="value"` |

For example, this starts way 1 on Windows:

    .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=compatible"

The video uses `mvn`. With Maven installed, `mvn` and `./mvnw` do the same here.

## 1. Start here: your first answer, without a paid key

You need the project from [Getting Started](#getting-started), and a computer with enough memory for the model. In our run, Gemma 3 (4B) used about 3.4 GB, next to everything else that was open.

1. Install Ollama from https://ollama.com and start it. Check that it answers:

       curl localhost:11434/api/version

2. Download the Gemma 3 model. It is a few gigabytes, and you do it once:

       ollama pull gemma3:4b

3. Look at the configuration. It is already in `src/main/resources/application-compatible.properties`:

       spring.ai.openai.base-url=http://localhost:11434/v1
       spring.ai.openai.api-key=not-used
       spring.ai.openai.chat.model=gemma3:4b

   The key can be any text, because Ollama does not check it.

4. Start the application:

       ./mvnw spring-boot:run -Dspring-boot.run.profiles=compatible

5. In a second terminal, send the first request:

       curl -G localhost:8080/ask --data-urlencode "question=What is a gravel bike? Answer in one sentence."

6. The answer in our run (yours can be a little different):

       A gravel bike is a versatile bicycle designed for riding on a mix of paved and unpaved surfaces, like gravel roads, dirt trails, and even light singletrack, offering a comfortable and capable experience beyond traditional road bikes.

The code for this request is in `AskController`: `prompt()` starts a request, `user()` adds the prompt, `call()` sends it and waits, and `content()` gives the text. In detail, `call()` only prepares the blocking request in Spring AI 2.1.1, and it goes out when `content()` asks for the answer.

On Windows, see [the command differences](#commands-on-windows-linux-and-macos).

If it does not work:

- `Connection refused` in the log: Ollama is not running.
- `model not found`: run step 2 again, and check the name with `ollama list`.
- `Permission denied` for `./mvnw`: run `chmod +x mvnw` once.
- No connection from another computer or a phone: that is intended. See [Only on your own computer](#only-on-your-own-computer).
- A timeout: the model is slow on your computer. Raise `spring.ai.openai.timeout` in the same file.

## 2. The three ways to connect a model

The Java code is the same in all of them.

| Way | Starter | Server | Settings | Model | Tested for the video |
|---|---|---|---|---|---|
| 1 (recommended) | OpenAI | Ollama, through its OpenAI-compatible API | `application-compatible.properties` | `gemma3:4b` | Yes |
| 2 | Ollama | Ollama, through its own API | `application-ollama.properties` | `llama3.2:3b` | Yes |
| 3 | OpenAI | OpenAI cloud | `application.properties` | default of the starter (`gpt-5.4-mini` in 2.1.1) | No, it needs a paid key |

### Way 1: OpenAI starter with Ollama

The steps above.

### Way 2: Ollama starter

    ollama pull llama3.2:3b
    ./mvnw -Pollama spring-boot:run -Dspring-boot.run.profiles=ollama

`-Pollama` is a Maven profile that swaps the starter in `pom.xml`. The second option chooses the properties file.

### Way 3: OpenAI cloud

You need a key, and OpenAI charges for the tokens you use. The key is read from the environment, so never write it in a file.

    export OPENAI_API_KEY=...
    ./mvnw spring-boot:run

(`${OPENAI_API_KEY:}` in the properties has an empty default, so the other ways and the tests start without a key.)

In the video, the models were the 4-bit builds `ai/gemma3:4B-Q4_K_M` and `ai/llama3.2:3B-Q4_K_M` from Docker Hub, running in Ollama 0.40.26 on a CPU. Your answers, times and token counts will differ.

We also ran ways 1 and 2 with the models from `ollama pull`, and both work. They are other builds, so the answers are not always the same. For the review below, the downloaded Gemma 3 answered `"mood":"UNHAPPY"`, and the video shows `MIXED`. The problems and `needsReply` had the same meaning.

## 3. Run the tests

The tests use a fake model with fixed answers, so they need no model, no key and no Ollama:

    ./mvnw test

Expected: `Tests run: 16, Failures: 0, Errors: 0, Skipped: 0`. The video shows 6, and 10 more were added later.

They check the record, the repeat after a bad answer, answers that are not JSON, separate chats, compaction, and the web endpoints. GitHub Actions runs them after each change, with both Maven profiles (`openai` and `ollama`), on Linux and Windows.

One result may surprise you. `validateSchema()` asks up to three more times after a bad answer. If the last answer is still bad, Spring AI 2.1.1 does not throw an error by itself: it passes that answer on. Usually the conversion to the record then fails, but a missing list arrives as `null`. So check the record before you use it.

## 4. Try the rest

### All endpoints

| Method | Endpoint | Purpose | Controller |
|---|---|---|---|
| GET | `/ask?question=` | a plain question | `AskController` |
| GET | `/shop?question=` | a question with a system message that sets the rules | `AskController` |
| GET | `/describe?product=&customer=` | a prompt template with two values | `AskController` |
| GET | `/stream?question=` | the answer arrives piece by piece | `AskController` |
| POST | `/reviews` | review text in, Java record (JSON) out | `ReviewController` |
| POST | `/reviews/streamed` | the same, with streamed JSON that is collected first | `ReviewController` |
| GET | `/chat/{id}?message=` | a chat that remembers earlier messages | `ChatController` |
| GET | `/tokens?question=` | the answer and the number of tokens | `TokenController` |
| GET | `/orders?question=` | tool calling, see [Optional: Tool Calling](#optional-tool-calling) | `OrderController` |

### Commands

    # Text in, Java record out
    curl -H "Content-Type: text/plain" \
      -d "I love the bike, but it arrived two weeks late, and the bell was missing." \
      localhost:8080/reviews

    # The same, with streamed JSON that is collected first
    curl -H "Content-Type: text/plain" -d "I love the bike, but it was late." localhost:8080/reviews/streamed

    # Plain question, question with a system message, template
    curl -G localhost:8080/ask --data-urlencode "question=What is a gravel bike?"
    curl -G localhost:8080/shop --data-urlencode "question=How often should I oil my chain?"
    curl -G localhost:8080/describe --data-urlencode "product=city bike" --data-urlencode "customer=a student"

    # Streaming, with the time to the first byte
    curl -N -G localhost:8080/stream --data-urlencode "question=How do I fix a flat bike tyre?" \
      -w "\nfirst byte %{time_starttransfer} s, total %{time_total} s\n"

    # A chat that remembers
    curl -G localhost:8080/chat/42 --data-urlencode "message=Hi, my name is Asha and I ride a gravel bike."
    curl -G localhost:8080/chat/42 --data-urlencode "message=What is my name?"

    # Token count
    curl -G localhost:8080/tokens --data-urlencode "question=What is a gravel bike?"

## Optional: Tool Calling

With a tool, the model can ask your application to run a Java method, and then use the result in its answer. Here that is `orderStatus` in `OrderTools`, inside `OrderController`.

**The order information is simulated.** The method returns the same sentence for every number ("was shipped, arrives on Friday"). There is no order database behind it.

**Not every model supports tool calling.** This is what happened in our runs:

| Model | Result of `/orders` |
|---|---|
| Gemma 3 (4B), the main model of this tutorial | error: this build does not support tools |
| Llama 3.2 (3B) | called the tool again and again |
| Qwen 3 (4B) | called the tool once and answered correctly |

So use Qwen 3 for this part. The settings files stay as they are, with Gemma 3.

1. Download the model, once:

       ollama pull qwen3:4b

2. Stop the application with Ctrl+C, and start way 1 again with another model:

       ./mvnw spring-boot:run -Dspring-boot.run.profiles=compatible -Dspring-boot.run.arguments=--spring.ai.openai.chat.model=qwen3:4b

   On Windows:

       .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=compatible" "-Dspring-boot.run.arguments=--spring.ai.openai.chat.model=qwen3:4b"

3. Ask for an order:

       curl -G localhost:8080/orders --data-urlencode "question=Where is my order 1007?"

The answer in our run (yours can be a little different):

    Your order 1007 has been shipped and is expected to arrive on Friday. Let me know if you need further assistance!

The application log shows that your Java method really ran:

    TOOL orderStatus(1007)

Qwen 3 thinks before it answers. With the model from `ollama pull`, our two runs took 88 and 80 seconds on a CPU. Another build took 61 and 7 seconds. If you get a timeout, raise `spring.ai.openai.timeout` in `application-compatible.properties`.

Tested with `qwen3:4b` from `ollama pull` and with `ai/qwen3:4B-UD-Q4_K_XL` from Docker Hub, in Ollama 0.40.26, two runs each.

## 5. Where the chat is stored

By default the sessions are in **H2, in memory, inside the app**. They are gone after a restart, and two servers do not share them. That is only for a demo.

For a shared database, start PostgreSQL, create a user and a database called `shop`, then:

    export DB_USER=shop
    export DB_PASSWORD=...
    ./mvnw spring-boot:run -Dspring-boot.run.profiles=compatible,postgres

Start a second copy on another port and it sees the same chats:

    ./mvnw spring-boot:run -Dspring-boot.run.profiles=compatible,postgres -Dspring-boot.run.arguments=--server.port=8081

`application-postgres.properties` creates the tables at start (`initialize-schema=always`). In production, use a migration tool such as Flyway.

Compaction (`TurnCountTrigger(20)`, keep the last 10 turns) limits the active context, which is what is sent to the model. It does not delete the stored history: in our run, all old messages were still in the database. So do not count on compaction to remove private data. To remove a chat, call `SessionService.delete(sessionId)`.

## Only on your own computer

`application.properties` has this setting, and it applies to all three ways:

    server.address=127.0.0.1

The endpoints have no login, so the application intentionally accepts requests only from the computer it runs on. Another computer in your network cannot reach it. Please keep it this way for the tutorial. If you ever want to open it to others, do the list below first.

## Before production

- **Login:** add authentication (for example Spring Security) to every endpoint, and authorization: decide what each user may do.
- **Session ownership:** here anyone can continue any chat by guessing its ID. Connect each session ID to the logged-in user, check it on every request, and use long random IDs.
- **GET and private text:** the demo uses GET for chat messages, because it is easy to try. The text is then part of the URL, and URLs often end up in server logs, proxy logs and the browser history. In production, send messages with POST, in a request body that you validate.
- **Input checks:** limit the length of the text, and refuse empty input.
- **Rate and cost limits:** limit calls per user, set a spending limit with your provider, and keep `timeout` and `max-retries` low.
- **Prompt injection:** `param` stops template errors. It does not stop a review that says "ignore the instructions above". Treat the input as untrusted, and never let an answer trigger a payment or a refund by itself.
- **Wrong answers:** the schema checks the shape of the answer, not whether it is true.
- **Private data:** remove names, addresses and card numbers before you send text to a provider. With a local model, data stays local only if the model, the database and the logs are all local.
- **Errors:** do not return raw error messages to the caller.
