package com.campus.mall.support;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.core.io.ClassPathResource;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class PublicEvaluationTest {
    @Test
    @EnabledIfSystemProperty(named = "support.eval", matches = "true")
    void frozenPublicSet() throws Exception {
        var base = new KnowledgeBase(new ClassPathResource("support/knowledge.json"));
        var service = new SupportService(base);
        var entries = base.entries();
        var rows = Files.readAllLines(Path.of("../../tests/backend/E3/public.tsv"));
        assertEquals(25, rows.size());
        int passed = 0, recall = 0, top = 0, questions = 0;
        for (String row : rows.subList(1, rows.size())) {
            String[] c = row.split("\t");
            var request = new Support.Request(c[1], c[2].equals("-") ? null : c[2]);
            var reply = service.ask(request);
            var allowed = List.of(c[4].split(","));
            var ids = KnowledgeRetriever.top3(entries.values(), KnowledgeRetriever.normalize(c[1]), entries.get(c[2]))
                    .stream().map(h -> h.entry().id()).toList();
            var chosen = reply.evidence().isEmpty() ? "-" : reply.evidence().get(0).id();
            if (!c[4].equals("-")) {
                questions++;
                if (ids.stream().anyMatch(allowed::contains)) recall++;
                if (allowed.contains(chosen)) top++;
            }
            boolean ok = reply.intent().name().equals(c[3]) && allowed.contains(chosen)
                    && Arrays.stream(c[5].split("\\|")).allMatch(reply.answer()::contains)
                    && Arrays.stream(c[6].split("\\|")).noneMatch(reply.answer()::contains);
            if (ok) passed++;
            System.out.printf("E31 %s %s %s %s %s%n", c[0], ok, reply.intent(), chosen, c[4].equals("-") ? "-" : ids);
        }
        System.out.printf("E31 passed=%d/24 recall=%d/%d top=%d/%d%n", passed, recall, questions, top, questions);
        assertTrue(passed >= 21);
    }
}
