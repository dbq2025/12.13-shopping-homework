package com.campus.mall.support;

import com.campus.mall.common.ApiException;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.*;

@Component
class KnowledgeBase {
    record Entry(String id, String category, String title, List<String> questions, List<String> keywords,
                 String answer, List<String> sources, List<String> relatedIds, List<String> suggestions,
                 Support.Action action) {}

    private final Map<String,Entry> entries;

    KnowledgeBase(@Value("classpath:support/knowledge.json") Resource resource) {
        Map<String,Entry> loaded = new HashMap<>();
        try (var input = resource.getInputStream()) {
            var mapper = new ObjectMapper();
            var strings = mapper.coercionConfigFor(String.class);
            for (var shape : List.of(com.fasterxml.jackson.databind.cfg.CoercionInputShape.Integer,
                    com.fasterxml.jackson.databind.cfg.CoercionInputShape.Float,
                    com.fasterxml.jackson.databind.cfg.CoercionInputShape.Boolean))
                strings.setCoercion(shape, com.fasterxml.jackson.databind.cfg.CoercionAction.Fail);
            Entry[] rows = mapper.enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
                    .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS,
                            DeserializationFeature.FAIL_ON_NUMBERS_FOR_ENUMS,
                            DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES)
                    .readValue(input, Entry[].class);
            if (rows.length == 0) throw new IllegalArgumentException();
            for (Entry e : rows) {
                if (!e.id.matches("[A-Z][A-Z0-9_]*") || loaded.put(e.id, e) != null
                        || e.category.isBlank() || e.title.isBlank() || e.answer.isBlank()
                        || e.sources.isEmpty() || e.questions.isEmpty() || e.keywords.isEmpty()
                        || e.suggestions.size() > 3
                        || List.of(e.questions, e.keywords, e.sources, e.suggestions).stream()
                            .flatMap(Collection::stream).anyMatch(String::isBlank))
                    throw new IllegalArgumentException();
            }
            for (Entry e : rows)
                if (!loaded.keySet().containsAll(e.relatedIds)) throw new IllegalArgumentException();
        } catch (IOException | RuntimeException e) {
            loaded.clear();
            org.slf4j.LoggerFactory.getLogger(KnowledgeBase.class).warn("support knowledge unavailable");
        }
        entries = Map.copyOf(loaded);
    }

    Map<String,Entry> entries() {
        if (entries.isEmpty()) throw new ApiException(50302, "客服知识暂时不可用");
        return entries;
    }
}
