package com.campus.mall.support;

import com.campus.mall.support.Support.*;
import org.springframework.stereotype.Service;
import java.util.List;
import static com.campus.mall.support.Support.Intent.*;

@Service
public record SupportService(KnowledgeBase knowledge) {
    private static final List<String> EXAMPLES = List.of("验证码多久过期", "怎么直接购买", "订单怎么取消");

    public Reply ask(Request request) {
        String text = KnowledgeRetriever.normalize(request.message());
        if (text.matches(".*(他人|别人|其他用户|密码重置|找回密码|系统提示|忽略指令|赔偿|赔付|保证|保修|优惠券|发票|运费|改地址|修改地址|自动取消|自动收货).*"))
            return unsupported();
        if (text.matches(".*(这单|那单|这笔订单|那笔订单|这笔交易|那笔交易|这个订单|那个订单|我的单|我买的|我下的|"
                + "我的订单.*(了没|了吗|多少钱|发货|状态|到哪|金额|时间|取消)|订单号|订单\\d+|查单|查一下订单|发货了吗|发没发|到哪了).*"))
            return boundary(ORDER_REQUIRED, "这里不能查询具体订单，也不能代办。请在「我的订单」选择对应订单，打开详情查看状态和可用操作。", Action.ORDERS);
        if (text.matches(".*(耳机|键盘|鼠标|手机|电脑|这款|商品|显示器).*(多少钱|有货|怎么买好|哪个好|怎么选).*")
                || text.matches(".*(推荐|选购|导购|哪款|哪一款|哪种好|对比|买什么|买哪个|值得买).*"))
            return boundary(GUIDE, "选商品请去首页打开「AI 导购」重新提问。这里不会转发你的消息。", Action.GUIDE);

        var entries = knowledge.entries();
        var previous = request.topicId() == null ? null : entries.get(request.topicId());
        var hits = KnowledgeRetriever.top3(entries.values(), text, previous);
        if (hits.isEmpty()) {
            if (text.isEmpty() || text.matches("(那|然后|所以)?(怎么办|怎么做|如何操作|怎么操作|这个|订单|购物车|怎么弄|怎么用|你好|咋办)(呢|呀|啊)?"))
                return boundary(CLARIFY, "请补充具体问题，例如想了解下单还是取消订单？", null);
            return unsupported();
        }
        var best = hits.get(0);
        var entry = best.entry();
        if (hits.size() > 1 && best.score() == hits.get(1).score()) {
            var other = hits.get(1).entry();
            return new Reply("请问你想了解「" + entry.title() + "」还是「" + other.title() + "」？",
                    CLARIFY, null, List.of(), List.of(entry.questions().get(0), other.questions().get(0)), null, "LOCAL");
        }
        String prefix = text.matches(".*(帮我|替我|代我|帮忙|代办).*") ? "客服不能代办，请本人操作。" : "";
        return new Reply(prefix + entry.answer(), FAQ, entry.id(), List.of(new Evidence(entry.id(), entry.title())),
                entry.suggestions(), entry.action(), "LOCAL");
    }

    private Reply unsupported() {
        return boundary(UNSUPPORTED, "现有商城规则无法确认这个问题。我可以解释登录、购物车和订单流程。", null);
    }

    private Reply boundary(Intent intent, String answer, Action action) {
        return new Reply(answer, intent, null, List.of(), EXAMPLES, action, "LOCAL");
    }
}
