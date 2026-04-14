package org.example;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public class VectorStore {
    public class vectorStoreItem {
        public float[] emmbedding;
        public String document;
    }

    private List<vectorStoreItem> vectorStore;

    public VectorStore() {
        vectorStore = new ArrayList<>();
    }

    public void addEmbedding(float[] embedding, String document) {
        vectorStoreItem item = new vectorStoreItem();
        item.emmbedding = embedding;
        item.document = document;
        vectorStore.add(item);
    }

    public String[] search(float[] query, int k) {
        // 计算query和store中每个doc的相似度，取最相似的k个
        return vectorStore.stream().
                        sorted(Comparator.comparingDouble(vc -> -cosineSimilarity(query, vc.emmbedding)))
                        .limit(k)
                        .map(vc -> vc.document)
                        .toArray(String[]::new);
    }

    private double cosineSimilarity(float[] vector1, float[] vector2) {
        // 计算余弦相似度，cos(a, b) = a * b / |a| * |b|
        double dotProduct = 0.0;
        double normA = 0.0;
        double normB = 0.0;
        for (int i = 0; i < vector1.length; i++) {
            dotProduct += vector1[i] * vector2[i];
            normA += Math.pow(vector1[i], 2);
            normB += Math.pow(vector2[i], 2);
        }
        return dotProduct / (Math.sqrt(normA) * Math.sqrt(normB));
    }
}
