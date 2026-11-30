# Real photo data never leaves the user's devices, including during development

The index holds the text of the user's photos: names, account numbers and messages of other people. During development it would be convenient to send images, OCR text or queries to cloud APIs (for labeling, extraction or query generation) or to show them to the coding assistant. We decided that every step that touches real data runs locally on the phone or the developer's laptop. Real data lives outside the repository (`~/timlai-data/`). The coding assistant works only with code, aggregate metrics and samples the user has redacted; specific failures are debugged with scripts the user runs and reads locally.

## Consequences

- Constructed queries, captions and predicted queries used in experiments come from local models only.
- Test fixtures in the repository are synthetic, never derived from real photos.
