package com.campus.mall.assistant;

import com.campus.mall.assistant.Assistant.Request;
import com.campus.mall.assistant.AssistantRules.Query;
import com.campus.mall.category.CategoryMapper.Category;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;

@Component
final class AssistantModelClient {
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2))
            .followRedirects(HttpClient.Redirect.NEVER).version(HttpClient.Version.HTTP_1_1).build();
    private final Semaphore slots = new Semaphore(2);
    private final ObjectMapper json;
    private final String prompt, name, key;
    private final URI endpoint;
    private final int timeout;

    AssistantModelClient(ObjectMapper json, @Value("${mall.ai.enabled:false}") boolean enabled,
                         @Value("${mall.ai.base-url:}") String base, @Value("${mall.ai.model:}") String name,
                         @Value("${mall.ai.api-key:}") String key, @Value("${mall.ai.timeout-ms:8000}") int timeout)
            throws IOException {
        this.json = json;
        this.name = name;
        this.key = key;
        this.timeout = timeout>0 ? Math.min(timeout,8000) : 8000;
        this.endpoint = enabled && !name.isBlank() && !key.isBlank() ? endpoint(base,key) : null;
        this.prompt = new ClassPathResource("prompts/assistant-system.txt").getContentAsString(StandardCharsets.UTF_8);
    }

    static URI endpoint(String base, String key) {
        try {
            URI uri = URI.create(base);
            if (uri.getHost()==null || uri.getRawUserInfo()!=null || uri.getRawQuery()!=null ||
                    uri.getRawFragment()!=null || uri.getPort()>65535 || uri.getPort()==0) return null;
            boolean local = "localhost".equalsIgnoreCase(uri.getHost()) || "127.0.0.1".equals(uri.getHost());
            if (!"https".equalsIgnoreCase(uri.getScheme()) &&
                    !("http".equalsIgnoreCase(uri.getScheme()) && local && "mock-only".equals(key))) return null;
            return URI.create(base.replaceFirst("/+$","")+"/chat/completions");
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }

    private String payload(Request req, List<Category> categories) throws IOException {
        var c = req.context();
        var previous = new HashMap<String,String>();
        categories.stream().filter(x -> x.id().equals(c.categoryId())).findFirst()
                .ifPresent(x -> previous.put("category",x.name()));
        previous.put("minPrice",c.minPrice());
        previous.put("maxPrice",c.maxPrice());
        previous.put("color",c.color());
        previous.put("model",c.model());
        var input = Map.of("message",req.message(),"categories",categories.stream().map(Category::name).toList(),
                "previousFilters",previous,"referenceCount",c.references().size(),
                "hasFocus",c.focus()!=null,"hasCurrentProduct",req.currentProductId()!=null);
        var messages = List.of(Map.of("role","system","content",prompt),
                Map.of("role","user","content",json.writeValueAsString(input)));
        return json.writeValueAsString(Map.of("model",name,"messages",messages,"temperature",0.1,
                "max_tokens",256,"enable_thinking",false,"stream",false,"response_format",Map.of("type","json_object")));
    }

    // 仅模型边界降级。数据库操作在调用方执行，不能把数据库异常误报为模型异常。
    Query parse(Request req, List<Category> categories, Query local) {
        if (endpoint==null || !slots.tryAcquire()) return null;
        CompletableFuture<HttpResponse<byte[]>> pending = null;
        try {
            var request = HttpRequest.newBuilder(endpoint).timeout(Duration.ofMillis(timeout))
                    .header("Authorization","Bearer "+key).header("Content-Type","application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload(req,categories))).build();
            pending = client.sendAsync(request,HttpResponse.BodyHandlers.ofByteArray());
            // 同时限制响应头和正文等待时间，慢速正文也不能一直占用并发名额。
            var response = pending.get(timeout,TimeUnit.MILLISECONDS);
            if (response.statusCode()!=200 || response.body().length>65536) return null;
            return AssistantModelParser.parse(response.body(),req,categories,local);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return null;
        } catch (IOException | ExecutionException | TimeoutException | RuntimeException failure) {
            return null;
        } finally {
            if (pending!=null && !pending.isDone()) pending.cancel(true);
            slots.release();
        }
    }
}
