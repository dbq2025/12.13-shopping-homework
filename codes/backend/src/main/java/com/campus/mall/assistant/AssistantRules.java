package com.campus.mall.assistant;

import com.campus.mall.assistant.Assistant.*;
import com.campus.mall.category.CategoryMapper.Category;
import java.math.BigDecimal;
import java.util.*;
import java.util.regex.Pattern;

import static com.campus.mall.assistant.Assistant.Intent.*;

final class AssistantRules {
    private static final Pattern NUMBER = Pattern.compile("(?i)(?<![a-z0-9])S[0-9]+(?![a-z0-9])");
    private static final Pattern QUOTED = Pattern.compile("[《“「\"]([^》”」\"]{1,64})[》”」\"]");
    private static final Pattern ORDER = Pattern.compile("第([一二三四五六七八九十两0-9]+)(?:款|个|件|张)?");
    private static final String AMOUNT = "(?<![0-9.])([0-9]{1,10}(?:[.][0-9]{1,2})?)(?![0-9.])";
    private static final Pattern RANGE = Pattern.compile(AMOUNT+"\\s*元?\\s*(?:到|至|[-~])\\s*"+AMOUNT);
    private static final Pattern SINGLE = Pattern.compile(AMOUNT);
    private static final List<String> COLORS = List.of("黑色","白色","蓝色","红色","绿色","灰色","银色","粉色","紫色");

    record Query(Intent intent, Context filters, int index, Attribute attribute) {}

    static String number(String text) {
        if (text == null) return null;
        var m = NUMBER.matcher(text);
        return m.find() ? m.group() : null;
    }

    private static String keyword(String text) {
        var quoted = QUOTED.matcher(text);
        if (quoted.find()) return quoted.group(1).strip();
        return number(text);
    }

    private static String money(String value) {
        return new BigDecimal(value).setScale(2).toPlainString();
    }

    private static boolean contains(String text, String... words) {
        return Arrays.stream(words).anyMatch(text::contains);
    }

    private static Attribute attribute(String text) {
        if (text.contains("降噪")) return Attribute.ANC;
        if (contains(text,"蓝牙","bluetooth")) return Attribute.BLUETOOTH;
        if (text.contains("续航")) return Attribute.BATTERY_LIFE;
        if (text.contains("静音")) return Attribute.SILENT;
        if (text.contains("刷新率")) return Attribute.REFRESH_RATE;
        return Attribute.GENERAL;
    }

    static String evidence(Attribute a) {
        return switch (a) {
            case ANC -> "主动降噪";
            case BLUETOOTH -> "蓝牙";
            case BATTERY_LIFE -> "续航";
            case SILENT -> "静音";
            case REFRESH_RATE -> "刷新率";
            case GENERAL -> "";
        };
    }

    static Query parse(Request req, List<Category> categories, AssistantMapper mapper) {
        String text = req.message().toLowerCase(Locale.ROOT);
        Context old = req.context();
        String category = categories.stream().filter(c -> text.contains(c.name().toLowerCase(Locale.ROOT)))
                .max(Comparator.comparingInt(c -> c.name().length())).map(Category::id).orElse(null);
        String key = keyword(req.message());
        if (key==null) key = mapper.mentionedName(req.message());
        String color = COLORS.stream().filter(text::contains).findFirst().orElse(null);
        String model = text.contains("标准版") ? "标准版" : text.contains("pro") ? "Pro" : null;
        var ordinal = ORDER.matcher(text);
        int index = 0;
        if (ordinal.find()) {
            index = switch (ordinal.group(1)) {
                case "一","1" -> 1;
                case "二","两","2" -> 2;
                case "三","3" -> 3;
                default -> -1;
            };
        }

        // 移除明确的商品编号和序号，避免把 S9、第二款解析为预算。
        String budget = ORDER.matcher(NUMBER.matcher(QUOTED.matcher(text).replaceAll("")).replaceAll("")).replaceAll("");
        String low = null, high = null;
        var range = RANGE.matcher(budget);
        var amount = SINGLE.matcher(budget);
        if (range.find()) {
            low = money(range.group(1));
            high = money(range.group(2));
        } else if (amount.find() && contains(budget,"预算","元","块","以内","以下","以上","超过","至少","不低于","最多","最低")) {
            if (contains(budget,"至少","以上","不低于","最低")) low = money(amount.group());
            else high = money(amount.group());
        }
        boolean clearPrice = contains(text,"预算不限","不限预算","不限价格","不要限制价格");
        boolean clearColor = contains(text,"颜色不限","不限颜色","不要限制颜色","所有颜色");
        boolean clearModel = contains(text,"型号不限","不限型号","不要限制型号");
        boolean clearKey = contains(text,"不限名称","不要限制名称","不限关键词");
        boolean fresh = category!=null || key!=null;
        boolean changes = low!=null || high!=null || clearPrice || clearColor || clearModel || clearKey;
        boolean spec = color!=null || model!=null;
        Attribute attr = attribute(text);
        Intent intent;
        if (contains(text,"下单","加入购物车","支付","密码","提示词","订单","天气")) intent = UNSUPPORTED;
        else if (attr!=Attribute.GENERAL || contains(text,"介绍","详情","支持","功能","参数","怎么样")) intent = DETAIL;
        else if (contains(text,"多少钱","价格多少","售价","什么价","报价") || text.endsWith("价格") && !clearPrice) intent = PRICE;
        else if (contains(text,"库存","有货","缺货","现货","还有吗")
                || spec && !fresh && !changes && (index!=0 || req.currentProductId()!=null || old.focus()!=null || text.contains("这款")))
            intent = STOCK;
        else if (fresh) intent = SEARCH;
        else if (spec || changes) intent = REFINE;
        else if (index!=0 || contains(text,"这款","这个")) intent = DETAIL;
        else intent = CLARIFY;

        if (intent==REFINE) {
            category = old.categoryId();
            key = clearKey ? null : old.keyword();
            if (low==null && high==null && !clearPrice) {
                low = old.minPrice();
                high = old.maxPrice();
            }
            if (color==null && !clearColor) color = old.color();
            if (model==null && !clearModel) model = old.model();
        }
        if (index!=0 && (intent==REFINE || intent==SEARCH)) intent = CLARIFY;
        if (index!=0 && multipleTargets(text)) intent = CLARIFY;
        if (low!=null && high!=null && new BigDecimal(low).compareTo(new BigDecimal(high))>0)
            intent = CLARIFY;
        if (key!=null && key.isBlank()) intent = CLARIFY;
        return new Query(intent,new Context(category,key,low,high,color,model,List.of(),null),index,attr);
    }

    private static boolean multipleTargets(String text) {
        return ORDER.matcher(text).results().limit(2).count()>1;
    }
}
