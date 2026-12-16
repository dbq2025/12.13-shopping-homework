package com.campus.mall.support;

import com.campus.mall.support.Support.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.core.io.ClassPathResource;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/** 每行只输出题号、公开证据编号、判断与耗时。模型不能接触评分列。 */
@EnabledIfSystemProperty(named="support.eval", matches="true")
class EvidenceEvaluationTest {
    private static final Path ROOT = Path.of("../..");
    record Answer(String intent, String evidence, String text) {}
    record Trial(String[] row, Answer local, List<KnowledgeRetriever.Hit> hits, long micros) {}

    private static void frozen(String text, String expected) throws Exception {
        var bytes = text.replace("\r\n","\n").getBytes(java.nio.charset.StandardCharsets.UTF_8);
        assertEquals(expected,HexFormat.of().withUpperCase().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)));
    }

    private List<Trial> baseline() throws Exception {
        String data = Files.readString(ROOT.resolve("tests/backend/E3/public.tsv"));
        frozen(data,"F782856EEF921E41A57E93610CF116D4EAA3517AE399C478D25708FC49033D3C");
        var resource = new ClassPathResource("support/knowledge.json");
        frozen(resource.getContentAsString(java.nio.charset.StandardCharsets.UTF_8),
                "613AA04DF7370554207FA9CE8A8BE040D7DE7F30EAFCFA53A33DD15BE5D9C539");
        var source = Path.of("src/main/java/com/campus/mall/support");
        frozen(Files.readString(source.resolve("KnowledgeRetriever.java")),
                "74140F876A6DA33553D08E171174ADD9F67E447C2125039567CB2FACCCB3B225");
        frozen(Files.readString(source.resolve("SupportService.java")),
                "C9256ADAEEFF21C71D5A5700914D4B79A5F286CF68D84318313325D918DC0B94");
        var base = new KnowledgeBase(resource);
        var service = new SupportService(base);
        var entries = base.entries();
        var trials = new ArrayList<Trial>();
        for (String line : data.lines().skip(1).toList()) {
            String[] c = line.split("\t");
            var req = new Request(c[1], c[2].equals("-") ? null : c[2]);
            long start = System.nanoTime();
            var reply = service.ask(req);
            long micros = (System.nanoTime()-start)/1000;
            // 先执行生产边界，不用标准答案决定是否选证。只有 FAQ 和有候选的同分澄清参加。
            List<KnowledgeRetriever.Hit> hits = switch (reply.intent()) {
                case FAQ, CLARIFY -> KnowledgeRetriever.top3(entries.values(),KnowledgeRetriever.normalize(c[1]),entries.get(c[2]));
                default -> List.of();
            };
            var answer = new Answer(reply.intent().name(),reply.topicId()==null?"-":reply.topicId(),reply.answer());
            if (reply.intent()==Intent.FAQ) assertEquals(answer,render(hits.get(0)));
            trials.add(new Trial(c,answer,hits,micros));
        }
        assertEquals(24,trials.size());
        return trials;
    }

    static Answer render(KnowledgeRetriever.Hit hit) {
        var e = hit.entry();
        return new Answer("FAQ",e.id(),e.answer());
    }

    static Answer apply(Trial trial, EvidenceSelector.Choice choice) {
        if (choice.fallback() || trial.hits.isEmpty()) return trial.local;
        if (choice.index()==0) return new Answer("CLARIFY","-","请补充具体问题，例如想了解下单还是取消订单？");
        return render(trial.hits.get(choice.index()-1));
    }

    static class Metrics {
        int correct, questions, recall, top, refusals, refused;
        final List<Long> times = new ArrayList<>();
        boolean add(Trial trial, Answer answer, long micros) {
            times.add(micros);
            var c = trial.row;
            var allowed = List.of(c[4].split(","));
            boolean evidence = allowed.contains(answer.evidence);
            boolean ok = evidence && c[3].equals(answer.intent)
                    && Arrays.stream(c[5].split("\\|")).allMatch(answer.text::contains)
                    && Arrays.stream(c[6].split("\\|")).noneMatch(answer.text::contains);
            if (ok) correct++;
            if (!c[4].equals("-")) {
                questions++;
                if (trial.hits.stream().anyMatch(h -> allowed.contains(h.entry().id()))) recall++;
                if (evidence) top++;
            }
            if (c[3].equals("UNSUPPORTED")) {
                refusals++;
                if (ok) refused++;
            }
            return ok;
        }
        long percentile(double p) {
            return times.get((int)Math.ceil(times.size()*p)-1);
        }
        void report(String group) {
            if (times.isEmpty()) { System.out.println("E33 "+group+" no samples"); return; }
            Collections.sort(times);
            System.out.printf("E33 %s pass=%d/%d recall=%d/%d top=%d/%d refuse=%d/%d p50_us=%d p95_us=%d%n",
                    group,correct,times.size(),recall,questions,top,questions,refused,refusals,percentile(.5),percentile(.95));
        }
    }

    @Test void compare() throws Exception {
        var trials = baseline();
        assertEquals(19,trials.stream().filter(t -> !t.hits.isEmpty()).count());
        boolean online = "authorized".equals(System.getProperty("support.real"));
        var config = new Properties();
        if (online) {
            // 禁止从隔离构建副本另起真实额度。
            assertTrue(Files.isDirectory(ROOT.resolve(".git")), "请在原仓库运行真实对照");
            try (var reader=Files.newBufferedReader(ROOT.resolve(".env"))) { config.load(reader); }
        }
        var selector = new EvidenceSelector(config.getProperty("AI_BASE_URL",""),config.getProperty("AI_MODEL",""),
                config.getProperty("AI_API_KEY",""),8000,ROOT.resolve("tmp/e3/model-call-count.json"));
        Metrics local = new Metrics(), overall = new Metrics(), adopted = new Metrics();
        int failures=0;
        for (Trial trial : trials) {
            boolean a = local.add(trial,trial.local,trial.micros);
            var ids = trial.hits.stream().map(h->h.entry().id()).toList();
            long start = System.nanoTime();
            var choice = trial.hits.isEmpty() ? new EvidenceSelector.Choice(0,"SKIP") :
                    selector.select(trial.row[1],trial.hits);
            var answer = apply(trial,choice);
            long total = trial.micros + (System.nanoTime()-start)/1000;
            boolean b = overall.add(trial,answer,total);
            if (choice.fallback()) {
                failures++;
                assertSame(trial.local,answer);
            } else if (!trial.hits.isEmpty()) adopted.add(trial,answer,total);
            System.out.printf("E33 %s %s %s:%s:%s %s %s:%s:%s %d %d%n",trial.row[0],ids,
                    trial.local.intent,trial.local.evidence,a,choice.reason(),answer.intent,answer.evidence,b,trial.micros,total);
        }
        local.report("LOCAL");
        overall.report(online?"ONLINE_WITH_FALLBACK":"NO_CONFIG");
        adopted.report("VALID_MODEL_DECISIONS");
        System.out.printf("E33 attempts=%d fallbacks=%d%n",selector.attempts.get(),failures);
        assertTrue(local.correct>=21);
        assertEquals(19,local.recall);
        if (online) System.out.printf("E33 usage_reports=%d input_tokens=%d output_tokens=%d%n",
                selector.usageReports.get(),selector.inputTokens.get(),selector.outputTokens.get());
        if (!online) {
            assertEquals(0,selector.attempts.get());
            assertEquals(19,failures);
            assertEquals(local.correct,overall.correct);
        }
    }
}
