package com.dinecentral.search;

import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.allminilml6v2q.AllMiniLmL6V2QuantizedEmbeddingModel;
import org.springframework.stereotype.Component;

/**
 * Runs the small "all-MiniLM-L6-v2" model on this machine's CPU through ONNX Runtime. The model
 * file is packed inside the library jar, so nothing is downloaded and nothing leaves our server.
 * The "quantized" version stores the numbers in fewer bits: smaller and faster, slightly less precise.
 */
@Component
public class LocalTextEmbedder implements TextEmbedder {

    private final EmbeddingModel model = new AllMiniLmL6V2QuantizedEmbeddingModel();

    @Override
    public float[] embed(String text) {
        return model.embed(text).content().vector();
    }
}
