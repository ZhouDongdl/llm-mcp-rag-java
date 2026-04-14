package org.example;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import io.github.cdimascio.dotenv.Dotenv;
import okhttp3.*;

public class EmbeddingRetriever {
    private String embeddingModel;
    private VectorStore vectorStore;

    public EmbeddingRetriever(String embeddingModel) {
        this.embeddingModel = embeddingModel;
        this.vectorStore = new VectorStore();
    }

    public float[] embedDocument(String document) throws Exception {
        LogUtil.LogTitle("Embedding Document");
        float[] embedding = embed(document);
        this.vectorStore.addEmbedding(embedding, document);
        return embedding;
    }

    public float[] embedQuery(String query) throws Exception {
        LogUtil.LogTitle("Embedding Query");
        float[] embedding = embed(query);
        return embedding;
    }

    private float[] embed(String document) throws Exception {
        // 使用Embedding模型嵌入文本
        Dotenv dotenv = Dotenv.load();
        String model = this.embeddingModel;
        String apiKey = dotenv.get("EMBEDDING_KEY");
        String url = dotenv.get("EMBEDDING_BASE_URL") + "/embeddings";

        // 创建请求体
        JSONObject payload = new JSONObject();
        payload.put("model", model);
        payload.put("input", document);
        payload.put("encoding_format", "float");

        // 打印请求体（调试用）
        System.out.println("  Request body: " + payload.toJSONString());

        // 创建 OkHttp 客户端
        OkHttpClient client = new OkHttpClient();

        // 构建请求
        RequestBody body = RequestBody.create(
                payload.toJSONString(),
                MediaType.parse("application/json")
        );

        Request request = new Request.Builder()
                .url(url)
                .post(body)
                .addHeader("Authorization", "Bearer " + apiKey)
                .addHeader("Content-Type", "application/json")
                .build();

        // 发送请求
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new RuntimeException("Embedding request failed: " + response.code());
            }
            String responseBody = response.body().string();
            JSONObject data = JSONObject.parseObject(responseBody);


            // 获取 embedding
            JSONArray embeddingArray = data.getJSONArray("data")
                    .getJSONObject(0)
                    .getJSONArray("embedding");

            float[] res = new float[embeddingArray.size()];
            for (int i = 0; i < embeddingArray.size(); i++) {
                res[i] = embeddingArray.getFloatValue(i);
            }
            return res;
        }
    }

    public String[] retrieve(String query, int k) throws Exception {
        float[] embedding = this.embedQuery(query);
        return this.vectorStore.search(embedding, k);
    }
}
