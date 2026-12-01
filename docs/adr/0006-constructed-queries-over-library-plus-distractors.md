# Decide on constructed queries over the user's library plus distractors

Real queries can only come from the developer's own phone: no testers are available, and that library holds a few hundred indexed photos. With a few hundred photos every configuration scores close to the ceiling, and a few dozen real queries, typed by the person who wrote the ranking code, cannot resolve a 3-point difference. So the evaluation library is the developer's photos plus about 5,000 distractors (synthetic Vietnamese screenshots and public Vietnamese text images) that carry source and capture-time metadata like real photos. Decisions are made on constructed queries written by a local vision-language model that sees only the image, never the OCR text. Real queries from collection mode are reported alongside as a check.

## Consequences

- A change is kept only when Recall@5 rises by at least 3 points and the lower bound of a 95% bootstrap interval, resampled by target, is above zero.
- Queries are split into a development set and a test set by target, so queries about the same photo never sit on both sides.
- The query generator must differ from the model that writes captions and predicted queries.
- Distractor images never enter the repository. Synthetic screenshots use generic layouts, not copies of real apps.
- Quality numbers for every configuration are computed on the laptop. The phone, running a release-configured `benchmark` build, confirms the rankings on real data and measures latency.

## Considered options

- The developer's library alone: too small to separate configurations.
- Testers' phones in collection mode: no testers are available.
- Daily queries written from memory for photos shown the day before: closer to real queries, but a manual chore. Deferred unless predicted queries win clearly on constructed queries.
