# 0011: Mood search with local embeddings, pgvector, tags and a slang dictionary

**Status:** accepted and built (Phase 3)

**Context:** Customers should be able to search by feeling ("spicy", "sugar rush", "chatpata"), not only by exact words. Everything must be free, run on a fresh clone, and work offline.

**Decision:**
- **Embedding model:** all-MiniLM-L6-v2 (quantized), via the `langchain4j-embeddings-all-minilm-l6-v2-q` jar. The model is inside the jar, so there is no key, download or network call. It sits behind our own `TextEmbedder` interface.
- **Vector store:** the `pgvector` extension in our existing PostgreSQL (384-dimension column, HNSW index, cosine distance). No new service. Built into a custom image (`db/Dockerfile`) on top of the same Alpine `postgres:16` image so existing data and text sorting remain compatible.
- **Indexing:** an `ApplicationRunner` embeds each dish at startup when its text fingerprint changed (idempotent). The index failing never stops the app from starting.
- **Hybrid retrieval and ranking:** nearest-N by vector UNION every dish carrying a requested taste tag; score = similarity + a small boost per matched tag; thresholds differ when taste words were recognised vs free text. Results carry the matched tags as the explanation.
- **Slang dictionary:** a small phrase-to-taste-tags map (chatpata, teekha, meetha, sugar rush, comfort food...) to cover what a small English model misses.
- Exact keyword search stays available (`?mode=exact`); smart search is the default.

**Why:** local + free + private; one database to run; explainable results; robust to the model's blind spots.

**Alternatives considered:** a hosted embeddings API (best quality, but paid or needs keys and sends data out); a dedicated vector DB such as Qdrant or Pinecone (another service, overkill for 36 rows); a multilingual model (better on Hindi, but larger and still weak on romanised Hindi); pure Postgres full-text search (no meaning matching).

**Trade-offs and limits:**
- Small model, English-centric: quality depends on the dictionary and tags for non-English words. A multilingual or larger model would improve it at the cost of size and speed.
- Thresholds and the tag boost were tuned by eye on 36 dishes; a bigger menu would need a proper evaluation set (queries with known good answers).
- Tags and the dictionary are hand-written and need maintenance; they could be generated or learned.
- The ONNX Runtime library is pinned to 1.17.x because Windows 11 ships a conflicting `onnxruntime.dll`; newer versions work on Linux but fail on Windows hosts.
- Embeddings are computed at startup in-process; at large scale this would move to a background job.
- HNSW is approximate and only pays off on big tables; at 36 rows Postgres scans exactly.
