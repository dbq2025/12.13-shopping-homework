package com.campus.mall.assistant;

import com.campus.mall.assistant.Assistant.*;
import java.math.BigDecimal;
import java.util.*;
import java.util.regex.Pattern;

/** 只承认格式明确的短句。原始描述不传给模型。 */
final class ProductFacts {
    private static final Pattern SPEC = Pattern.compile(
            "蓝牙版本：[0-9][.][0-9]|续航：约?[0-9]{1,3}小时|刷新率：[0-9]{1,3}Hz|尺寸：[0-9]{1,2}英寸|"+
            "分辨率：[0-9]{3,4}×[0-9]{3,4}|DPI：[0-9]{3,5}|连接方式：(有线|无线)|按键：(薄膜|剪刀脚|静音红轴|红轴|茶轴)|"+
            "适用场景：(办公|学习|游戏|通勤)(、(办公|学习|游戏|通勤))*");

    static Map<String,String> facts(Product p) {
        Map<String,String> values=new LinkedHashMap<>();
        Set<String> conflicts=new HashSet<>();
        if (p.description()==null) return values;
        for (String sentence : p.description().split("[。；;\\n]")) {
            String part=sentence.strip();
            if (SPEC.matcher(part).matches()) {
                String key=part.split("：")[0].replace("蓝牙版本","蓝牙");
                if (values.containsKey(key) && !values.get(key).equals(part)) conflicts.add(key);
                values.put(key,part);
            }
            for (Attribute attr:Attribute.values()) {
                if (attr==Attribute.GENERAL) continue;
                String key=AssistantRules.evidence(attr);
                if (part.matches("(支持|具备|配备)"+key)) values.putIfAbsent(key,part);
                else if (part.contains(key) && part.matches(".*(不支持|不具备|未|没有|无此|可能|未知|待确认|[?？]).*"))
                    conflicts.add(key);
            }
        }
        conflicts.forEach(values::remove);
        return values;
    }

    static List<String> reasons(Product p) {
        var facts=facts(p);
        List<String> reasons=new ArrayList<>();
        if (facts.containsKey("适用场景")) reasons.add(facts.remove("适用场景"));
        reasons.addAll(facts.values());
        if (p.recommended()) reasons.add("商城推荐");
        if (reasons.isEmpty()) reasons.add("当前规格有货");
        return reasons;
    }

    static String explain(Product p,String fact) {
        String advice=switch (fact) {
            case "支持主动降噪" -> "，想减少周围声音干扰时可以优先考虑";
            case "支持静音" -> "，适合在意按键声的共享空间";
            default -> fact.startsWith("续航") ? "，可结合每天使用时长选择" :
                    fact.startsWith("刷新率") ? "，选购前建议核对电脑的输出能力" : "";
        };
        return p.name()+"（"+p.color()+" "+p.model()+"） · "+fact+advice+"。";
    }

    static boolean matches(Product p, Scenario scene) {
        return scene!=null && facts(p).getOrDefault("适用场景","").contains(scene.label);
    }

    static List<Product> rank(List<Product> rows,Context c) {
        Comparator<Product> price=Comparator.comparing(p -> new BigDecimal(p.price()));
        Comparator<Product> order=switch (c.sort()) {
            case CHEAP -> price;
            case EXPENSIVE -> price.reversed();
            case RECOMMENDED -> Comparator.<Product,Boolean>comparing(p -> !matches(p,c.scenario()))
                    .thenComparing(p -> !p.recommended()).thenComparing(p -> c.keyword()==null && facts(p).isEmpty()).thenComparing(price);
        };
        return rows.stream().filter(p -> c.attributes().isEmpty() ||
                        c.attributes().stream().allMatch(a -> facts(p).containsKey(AssistantRules.evidence(a))))
                .sorted(Comparator.<Product,Boolean>comparing(p -> !p.name().equals(c.keyword()))
                        .thenComparing(order).thenComparingLong(p -> Long.parseLong(p.id())))
                .limit(3).toList();
    }

    static Comparison compare(Product a,Product b) {
        var left=facts(a);
        var right=facts(b);
        var keys=new LinkedHashSet<>(left.keySet());
        keys.addAll(right.keySet());
        List<List<String>> rows=new ArrayList<>();
        rows.add(List.of("价格","¥"+a.price(),"¥"+b.price()));
        rows.add(List.of("规格",a.color()+" "+a.model(),b.color()+" "+b.model()));
        rows.add(List.of("库存",String.valueOf(a.stock()),String.valueOf(b.stock())));
        for (var k:keys) rows.add(List.of(k,left.getOrDefault(k,"未提供"),right.getOrDefault(k,"未提供")));
        return new Comparison(new BigDecimal(a.price()).subtract(new BigDecimal(b.price())).abs().toPlainString(),rows);
    }
}
