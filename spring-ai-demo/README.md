# Spring AI demo: read customer reviews

The code from the video "Spring AI Tutorial for Java Developers | Build Your First AI App" (Code Refactored).

Versions: Java 21 (Spring AI needs 17 or newer), Spring Boot 4.2.1, Spring AI 2.1.1, Maven 3.9 or newer.

**This is a demo, not production code. Every endpoint is open. Read [Before production](#before-production) first.**

New to AI? You need basic Java and Spring Boot, and nothing else: no machine learning, no Python, and no paid API key for way 1.

| Name | What it is |
|---|---|
| Spring Boot | builds and runs the Java application |
| Spring AI | the Java framework that connects the application to AI models. It is not a model, and it does not train one |
| `ChatClient` | the Java API that the code uses to talk to a model |
| OpenAI | a provider, with models hosted in the cloud |
| Ollama | software that runs models on your own computer |
| Gemma, Llama | the actual AI models |

## 1. Start here: your first answer, without a paid key

You need Java 21, Maven, and a computer with enough memory for the model. In our run, Gemma 3 (4B) used about 3.4 GB, next to everything else that was open.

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

       mvn spring-boot:run -Dspring-boot.run.profiles=compatible

5. In a second terminal, send the first request:

       curl -G localhost:8080/ask --data-urlencode "question=What is a gravel bike? Answer in one sentence."

6. The answer in our run (yours can be a little different):

       A gravel bike is a versatile bicycle designed for riding on a mix of paved and unpaved surfaces, like gravel roads, dirt trails, and even light singletrack, offering a comfortable and capable experience beyond traditional road bikes.

The code for this request is in `AskController`: `prompt()` starts a request, `user()` adds the prompt, `call()` sends it and waits, and `content()` gives the text. In detail, `call()` only prepares the blocking request in Spring AI 2.1.1, and it goes out when `content()` asks for the answer.

On Windows, use `curl.exe`, and put each command on one line.

If it does not work:

- `Connection refused` in the log: Ollama is not running.
- `model not found`: run step 2 again, and check the name with `ollama list`.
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
    mvn -Pollama spring-boot:run -Dspring-boot.run.profiles=ollama

`-Pollama` is a Maven profile that swaps the starter in `pom.xml`. The second option chooses the properties file.

### Way 3: OpenAI cloud

You need a key, and OpenAI charges for the tokens you use. The key is read from the environment, so never write it in a file.

    export OPENAI_API_KEY=...
    mvn spring-boot:run

(`${OPENAI_API_KEY:}` in the properties has an empty default, so the other ways and the tests start without a key.)

In the video, the models were the 4-bit builds `ai/gemma3:4B-Q4_K_M` and `ai/llama3.2:3B-Q4_K_M` from Docker Hub, running in Ollama 0.40.26 on a CPU. Your answers, times and token counts will differ.

## 3. Run the tests

No model, no key and no network calls to a model are needed:

    mvn test

Expected: `Tests run: 6, Failures: 0, Errors: 0, Skipped: 0`.

## 4. Try the rest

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

    # Tool calling: needs a model that supports tools
    curl -G localhost:8080/orders --data-urlencode "question=Where is my order 1007?"

`/orders`: the Gemma 3 build in way 1 has no tool support and returned an error. Llama 3.2 (3B) called the tool again and again. Qwen 3 (4B) answered correctly.

## 5. Where the chat is stored

By default the sessions are in **H2, in memory, inside the app**. They are gone after a restart, and two servers do not share them. That is only for a demo.

For a shared database, start PostgreSQL, create a user and a database called `shop`, then:

    export DB_USER=shop
    export DB_PASSWORD=...
    mvn spring-boot:run -Dspring-boot.run.profiles=compatible,postgres

Start a second copy on another port and it sees the same chats:

    mvn spring-boot:run -Dspring-boot.run.profiles=compatible,postgres -Dspring-boot.run.arguments=--server.port=8081

`application-postgres.properties` creates the tables at start (`initialize-schema=always`). In production, use a migration tool such as Flyway.

Compaction (`TurnCountTrigger(20)`, keep the last 10 turns) only changes what is sent to the model. The old messages stay in the database. To remove a chat, call `SessionService.delete(sessionId)`.

## Before production

- **Login:** add authentication (for example Spring Security) to every endpoint.
- **Session ownership:** here anyone can read any chat by guessing its ID. Use long random IDs, and check that the session belongs to the logged-in user.
- **Input checks:** limit the length of the text, and refuse empty input.
- **Rate and cost limits:** limit calls per user, set a spending limit with your provider, and keep `timeout` and `max-retries` low.
- **Prompt injection:** `param` stops template errors. It does not stop a review that says "ignore the instructions above". Treat the input as untrusted, and never let an answer trigger a payment or a refund by itself.
- **Wrong answers:** the schema checks the shape of the answer, not whether it is true.
- **Private data:** remove names, addresses and card numbers before you send text to a provider. With a local model, data stays local only if the model, the database and the logs are all local.
- **Errors:** do not return raw error messages to the caller.
