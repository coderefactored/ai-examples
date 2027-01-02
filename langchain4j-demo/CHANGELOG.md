# Changelog

## Refinement, 2027-01-02

The 13 examples, their class names and their commands are the same as before.

### Changed

- `S03_ReturnTypes`: the e-mail is sent to the model once, not twice. `isPlausible` accepts a missing record. The example also shows a valid record with wrong values.
- `S05_Streaming`: no wrong time when the model finishes without any text.
- `S06_Picture`: the total is a `BigDecimal`. The receipt values are checked. A missing file, or a file that is not a PNG, gives a clear message.
- `Models` and `S13_OtherProvider`: optional environment variables `OLLAMA_BASE_URL`, `OLLAMA_TEXT_MODEL` and `OLLAMA_VISION_MODEL`. Without them, everything works as before.
- README: model settings, troubleshooting, and clearer limits of RAG, guardrails and approval.

### Added

- 12 tests (23 in total), with a document search test that needs no Ollama.
- A GitHub Actions workflow that builds and tests with Java 17 and 21.

## First version, 2027-01-02

- 13 examples and 11 tests, as shown in the video.
