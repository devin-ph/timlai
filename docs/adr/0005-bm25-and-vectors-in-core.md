# BM25 and vector search live in the core; SQLite is storage only

SQLite FTS5 is the obvious full-text engine, but the phone (SQLCipher) and the laptop (sqlite-jdbc) ship different SQLite builds, and FTS5's `unicode61` tokenizer does not fold "đ" to "d", so a query like "den" misses "đến". Vietnamese normalization and BM25 scoring are implemented in the Kotlin core, with postings stored in plain tables; vector search is a brute-force scan in memory, which takes a few milliseconds for tens of thousands of vectors. This keeps results identical on phone and laptop (ADR 0003) and avoids depending on SQLite extensions.

Revisit if libraries grow beyond roughly 100,000 indexed photos.
