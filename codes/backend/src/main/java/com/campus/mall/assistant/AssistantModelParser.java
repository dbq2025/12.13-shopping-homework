package com.campus.mall.assistant;

import com.campus.mall.assistant.Assistant.*;
import com.campus.mall.assistant.AssistantRules.*;
import com.campus.mall.category.CategoryMapper.Category;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.*;
import static com.campus.mall.assistant.Assistant.Intent.*;

final class AssistantModelParser {
    private static final ObjectMapper STRICT = new ObjectMapper()
            .enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    private static final List<String> FIELDS = List.of("intent","category","minPrice","maxPrice","color",
            "model","referenceIndex","useCurrentProduct","attributes","scenario","sort","clearFields");

    private static String text(JsonNode value) {
        if (value.isNull()) return null;
        if (!value.isTextual() || value.asText().isBlank() || value.asText().length()>64)
            throw new IllegalArgumentException();
        return value.textValue();
    }

    private static boolean money(String value) {
        return value==null || value.matches(Assistant.MONEY);
    }

    private static boolean conflicts(String explicit, String proposed) {
        return explicit!=null && !explicit.equals(proposed);
    }

    static String reason(byte[] body, Reply reply) throws IOException {
        var choice=STRICT.readTree(body).at("/choices/0");
        var content=choice.at("/message/content");
        if (!"stop".equals(choice.path("finish_reason").asText()) || !content.isTextual()) return null;
        var result=STRICT.readTree(content.textValue());
        if (!result.isObject() || result.size()!=2 || !result.path("ref").isTextual() ||
                !result.path("fact").isInt()) return null;
        String ref=result.get("ref").textValue();
        if (!ref.matches("P[123]")) return null;
        int pos=ref.charAt(1)-'1', index=result.get("fact").intValue()-1;
        if (pos>=reply.products().size() || index<0) return null;
        Product p=reply.products().get(pos);
        var reasons=p.reasons();
        if (index>=reasons.size()) return null;
        var scene=reply.context().scenario();
        if (!ProductFacts.matches(p,scene) && reply.products().stream().anyMatch(x -> ProductFacts.matches(x,scene)))
            return null;
        return "选购参考："+ProductFacts.explain(p,reasons.get(index));
    }

    static Query parse(byte[] body, Request request, List<Category> categories, Query local) throws IOException {
        var choice = STRICT.readTree(body).at("/choices/0");
        var content = choice.at("/message/content");
        if (!"stop".equals(choice.path("finish_reason").asText()) || !content.isTextual()) return null;
        var obj = STRICT.readTree(content.textValue());
        if (!obj.isObject() || obj.size()!=FIELDS.size() || !FIELDS.stream().allMatch(obj::has)) return null;
        Intent intent = Intent.valueOf(text(obj.get("intent")));
        String category = text(obj.get("category"));
        String id = category==null ? null : categories.stream().filter(c -> c.name().equals(category))
                .findFirst().orElseThrow().id();
        String low = text(obj.get("minPrice")), high = text(obj.get("maxPrice"));
        if (!money(low) || !money(high) || low!=null && high!=null && new BigDecimal(low).compareTo(new BigDecimal(high))>0)
            return null;
        String color = text(obj.get("color")), model = text(obj.get("model"));
        if (color!=null && !AssistantRules.COLORS.contains(color) ||
                model!=null && !List.of("Pro","标准版").contains(model)) return null;
        var ordinal = obj.get("referenceIndex");
        if (!ordinal.isNull() && (!ordinal.isInt() || ordinal.intValue()<1 ||
                ordinal.intValue()>request.context().references().size())) return null;
        int index = ordinal.intValue();
        var current = obj.get("useCurrentProduct");
        if (!current.isBoolean() || current.booleanValue() && (request.currentProductId()==null || index!=0)) return null;
        if (intent==COMPARE || !obj.get("attributes").isArray()) return null;
        List<Attribute> attrs=new ArrayList<>();
        for (var node:obj.get("attributes")) {
            var a=Attribute.valueOf(text(node));
            if (a==Attribute.GENERAL || attrs.contains(a)) return null;
            attrs.add(a);
        }
        if (!Set.copyOf(attrs).equals(Set.copyOf(local.filters().attributes()))) return null;
        Attribute attribute=local.attribute();
        String purpose=text(obj.get("scenario"));
        Scenario scene=purpose==null?null:Scenario.valueOf(purpose);
        if (local.filters().scenario()!=null && local.filters().scenario()!=scene) return null;
        String order=text(obj.get("sort"));
        Sort sort=order==null?Sort.RECOMMENDED:Sort.valueOf(order);
        if (sort!=local.filters().sort()) return null;
        if (!obj.get("clearFields").isArray()) return null;
        Set<Field> clear = EnumSet.noneOf(Field.class);
        for (var item : obj.get("clearFields")) if (!clear.add(Field.valueOf(text(item)))) return null;

        // 只接收本轮增量，禁止模型替换用户明确的条件、解除原约束或改写推荐序号。
        Context f = local.filters();
        boolean priceMatches = local.missingBudget() ? low!=null || high!=null
                : Objects.equals(low,f.minPrice()) && Objects.equals(high,f.maxPrice());
        if (!priceMatches || conflicts(f.categoryId(),id) || conflicts(f.color(),color) || conflicts(f.model(),model)
                || local.index()!=index || !clear.equals(local.clear())) return null;
        if (local.intent()!=CLARIFY && local.intent()!=intent) {
            // 首轮只识别出价格等条件时，模型可以补出隐含品类。
            if (local.intent()!=REFINE || intent!=SEARCH || id==null || !request.context().equals(Context.EMPTY))
                return null;
        }
        if (intent==REFINE && (!Objects.equals(f.color(),color) || !Objects.equals(f.model(),model))) return null;
        if (current.booleanValue() && (f.keyword()!=null || intent!=PRICE && intent!=STOCK && intent!=DETAIL)) return null;
        if (intent==SEARCH && (id==null && f.keyword()==null || index!=0 || current.booleanValue())) return null;
        if (intent==REFINE && (id!=null || index!=0 || current.booleanValue() ||
                color==null && model==null && low==null && high==null && clear.isEmpty() && attrs.isEmpty() && scene==null && sort==Sort.RECOMMENDED)) return null;
        if (intent!=REFINE && !clear.isEmpty() || intent!=DETAIL && intent!=SEARCH && intent!=REFINE && attribute!=Attribute.GENERAL)
            return null;
        if (local.intent()==CLARIFY && (local.index()!=0 || f.keyword()!=null && f.keyword().isBlank()
                || intent==REFINE && request.context().equals(Context.EMPTY))) return null;
        return new Query(intent,new Context(id,f.keyword(),low,high,color,model,List.of(),null,attrs,scene,sort),index,attribute,clear,false);
    }
}
