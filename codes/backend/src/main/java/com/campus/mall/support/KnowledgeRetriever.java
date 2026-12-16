package com.campus.mall.support;

import com.campus.mall.support.KnowledgeBase.Entry;
import java.text.Normalizer;
import java.util.*;

final class KnowledgeRetriever {
    record Hit(Entry entry, int score) {}

    static String normalize(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT)
                .replaceAll("(?U)[\\s\\p{P}]+", "");
    }

    static List<Hit> top3(Collection<Entry> entries, String text, Entry previous) {
        return entries.stream().map(e -> new Hit(e, score(e, text, previous)))
                .filter(hit -> hit.score >= 4)
                .sorted(Comparator.comparingInt(Hit::score).reversed().thenComparing(h -> h.entry.id()))
                .limit(3).toList();
    }

    private static int score(Entry e, String text, Entry previous) {
        if (e.questions().stream().map(KnowledgeRetriever::normalize).anyMatch(text::equals)) return 100;
        var matched = e.keywords().stream().filter(text::contains).toList();
        // “付款后能取消吗”中付款描述前提，取消才是目标操作。
        if (e.id().equals("ORDER_CANCEL") && text.matches(".*(付款|支付|付钱|付过钱|发货|下单).*?(取消|撤销|退单).*")
                && !text.matches(".*取消(收藏|勾选|全选).*")) return 15;
        if (e.id().equals("ORDER_RESTORE") && !matched.isEmpty() && text.contains("库存")) return 16;
        int longest = matched.stream().mapToInt(String::length).max().orElse(0);
        int score = longest * 2 + Math.min(2, Math.max(0, matched.size() - 1));

        // 仅允许省略主语的追问继承，关联关系本身不能产生新证据。
        if (previous != null && text.length() <= 12) {
            if (previous.id().equals(e.id())) {
                if (text.matches("(那|然后|所以)?(具体|要|该|应该)?(怎么|咋|如何)(操作|弄|做|办|处理)(呢|呀|啊|好)?"))
                    return 20;
                if (e.id().equals("ORDER_CANCEL") && text.matches("(那|如果)?(已经|已)?(付过款?|付过钱|付了款?|付钱|付款|支付)(了|后)?呢?"))
                    return 20;
            }
            if (score > 0 && previous.relatedIds().contains(e.id()) && text.startsWith("那")) score++;
        }
        return score;
    }
}
