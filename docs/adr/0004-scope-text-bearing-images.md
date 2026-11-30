# Scope: images that carry text

An indexed photo is a screenshot, an image saved from an app (Zalo, Messenger, downloads), or a camera photo whose OCR text passes a deliberately low threshold (slides, whiteboards, notices, paper receipts, menus). Camera photos without text are not indexed. Google Photos and Samsung Gallery are strongest on everyday photos, while text-heavy Vietnamese images searched with unaccented queries are where a new tool can be measurably better. Far fewer images also make first-run indexing short and on-device captioning feasible.

## Consequences

- Labels for everyday photos (food, scenery, people, pets) are dropped.
- Image embeddings are still computed for every indexed photo (memes, product shots and charts need them), so widening the scope later means removing the filter and re-indexing, not redesigning.

## Considered options

- Screenshots folder only: misses bank receipts friends send through Zalo.
- Everything except camera photos: misses photos of slides taken in class, a core student need.
- All photos: competes where the incumbents are strongest and multiplies indexing cost.
