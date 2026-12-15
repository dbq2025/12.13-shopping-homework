package com.campus.mall.assistant;

import com.campus.mall.assistant.Assistant.*;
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
    private static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger(AssistantModelClient.class);
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2))
            .followRedirects(HttpClient.Redirect.NEVER).version(HttpClient.Version.HTTP_1_1).build();
    private final Semaphore slots = new Semaphore(2);
    private final ObjectMapper json;
    private final String prompt, explanation, name, key;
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
        this.explanation=new ClassPathResource("prompts/assistant-reason.txt").getContentAsString(StandardCharsets.UTF_8);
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
        var previous = new HashMap<String,Object>();
        categories.stream().filter(x -> x.id().equals(c.categoryId())).findFirst()
                .ifPresent(x -> previous.put("category",x.name()));
        previous.put("minPrice",c.minPrice());
        previous.put("maxPrice",c.maxPrice());
        previous.put("color",c.color());
        previous.put("model",c.model());
        previous.put("attributes",c.attributes());
        previous.put("scenario",c.scenario());
        previous.put("sort",c.sort());
        var input = Map.of("message",req.message(),"categories",categories.stream().map(Category::name).toList(),
                "previousFilters",previous,"referenceCount",c.references().size(),
                "hasFocus",c.focus()!=null,"hasCurrentProduct",req.currentProductId()!=null);
        return messages(prompt,input);
    }

    private String messages(String prompt,Object input) throws IOException {
        var messages = List.of(Map.of("role","system","content",prompt),
                Map.of("role","user","content",json.writeValueAsString(input)));
        return json.writeValueAsString(Map.of("model",name,"messages",messages,"temperature",0.1,
                "max_tokens",256,"enable_thinking",false,"stream",false,"response_format",Map.of("type","json_object")));
    }

    // 仅模型边界降级。数据库操作在调用方执行，不能把数据库异常误报为模型异常。
    Query parse(Request req, List<Category> categories, Query local) {
        return call("intent",timeout,() -> payload(req,categories),
                bytes -> AssistantModelParser.parse(bytes,req,categories,local));
    }

    String explain(Reply reply,long deadline) {
        int remaining=(int)TimeUnit.NANOSECONDS.toMillis(deadline-System.nanoTime());
        if (remaining<500) return null;
        // 仅发送枚举及已验证的规格短句，不发送商品描述原文、用户问题、身份或数据库主键。
        var candidates=new LinkedHashMap<String,List<String>>();
        for (Product p:reply.products()) candidates.put("P"+(candidates.size()+1),p.reasons());
        var input=Map.of("scenario",Objects.toString(reply.context().scenario(),"GENERAL"),
                "attributes",reply.context().attributes(),"candidates",candidates);
        return call("reason",Math.min(remaining,timeout),() -> messages(explanation,input),
                bytes -> AssistantModelParser.reason(bytes,reply));
    }

    interface Payload { String get() throws IOException; }
    interface Decode<T> { T read(byte[] bytes) throws IOException; }

    private <T> T call(String stage,int wait,Payload body,Decode<T> decode) {
        if (endpoint==null) return null;
        if (!slots.tryAcquire()) {
            LOG.warn("assistant stage={} failure=busy",stage);
            return null;
        }
        long start=System.nanoTime();
        int status=0;
        String error=null;
        CompletableFuture<HttpResponse<byte[]>> pending = null;
        try {
            var request = HttpRequest.newBuilder(endpoint).timeout(Duration.ofMillis(wait))
                    .header("Authorization","Bearer "+key).header("Content-Type","application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body.get())).build();
            pending = client.sendAsync(request,HttpResponse.BodyHandlers.ofByteArray());
            // 同时限制响应头和正文等待时间，慢速正文也不能一直占用并发名额。
            var response = pending.get(wait,TimeUnit.MILLISECONDS);
            status=response.statusCode();
            if (status!=200 || response.body().length>65536) {
                error=status!=200?"http":"size";
                return null;
            }
            T result=decode.read(response.body());
            if (result==null) error="contract";
            return result;
        } catch (InterruptedException interrupted) {
            error="interrupted";
            Thread.currentThread().interrupt();
            return null;
        } catch (IOException | ExecutionException | TimeoutException | RuntimeException failure) {
            error=failure.getClass().getSimpleName();
            return null;
        } finally {
            if (pending!=null && !pending.isDone()) pending.cancel(true);
            slots.release();
            if (error!=null) LOG.warn("assistant stage={} failure={} status={} elapsedMs={}",
                    stage,error,status,TimeUnit.NANOSECONDS.toMillis(System.nanoTime()-start));
        }
    }
}
