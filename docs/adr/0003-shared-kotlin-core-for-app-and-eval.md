# One Kotlin search core shared by the Android app and the laptop evaluation harness

The product is the Android app; the laptop is only a development machine. Evaluating many configurations on the phone is slow: changing the embedding model means re-indexing the library on a 2021 mid-range phone, and every ranking change needs a rebuild and reinstall. A separate Python prototype would be fast but would drift from the Kotlin app. So the search core (Vietnamese normalization, query parsing, scoring, fusion, image preprocessing) is a pure Kotlin/JVM module with no Android dependencies, used both by the app and by a JVM evaluation CLI on the laptop.

## Consequences

- OCR runs only on the phone (ML Kit is Android-only); its output is exported to the laptop over USB.
- The laptop computes embeddings with the same quantized ONNX files the app ships, and image resizing happens inside the core, so both sides feed models identical tensors.
- A parity test checks that phone and laptop return the same results for the same queries. Quality numbers are computed on the laptop and confirmed on the phone; latency is measured on the phone, on a release-configured build (ADR 0006).

## Considered options

- Run everything, including evaluation, on the phone: faithful but too slow to iterate.
- Python on the laptop plus Kotlin in the app: two implementations of the same ranking logic that silently diverge.
