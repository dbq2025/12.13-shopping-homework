package com.campus.mall.support;

import com.campus.mall.common.ApiException;
import com.campus.mall.order.OrderService;
import com.campus.mall.order.Orders.*;
import com.campus.mall.support.Support.*;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import java.util.List;
import static com.campus.mall.support.Support.Intent.*;

@Service
public record OrderSupportService(OrderService orders, SupportRateLimiter limiter, KnowledgeBase knowledge) {
    private static final List<String> EXAMPLES = List.of("订单状态", "订单金额", "现在能做什么");

    public OrderReply ask(String user, long id, String message) {
        // 现有管理员查询以 null 表示不限制归属。客服绝不能走该分支。
        if (user == null || user.isBlank()) throw ApiException.unauthorized();
        limiter.checkOrder(user);
        Header header;
        try {
            header = orders.detail(user, id).header();
        } catch (DataAccessException e) {
            throw unavailable();
        }
        String text = KnowledgeRetriever.normalize(message);
        Intent intent = classify(text);
        Event event = intent == ORDER_TIME ? event(text, header) : null;
        Facts facts = new Facts(header.id(), header.status(), intent == ORDER_AMOUNT ? header.amount() : null,
                event == null || event.time() == null ? List.of() : List.of(event));
        return answer(intent, facts, event, text);
    }

    private Intent classify(String text) {
        if (text.matches(".*(退款|退货|售后|物流|快递|运单|送达|到货|多久到|什么时候到|预计|地址|手机|电话|收件|收货人|别人|他人|其他订单|另一单|为什么.*取消|取消原因|谁取消|催单|改价|发票|优惠|赔偿|代办).*")
                || text.matches(".*(帮我|代我|替我|帮忙|直接|自动|给我|代为|请)(立即|马上|把这单|把订单|现在)?(取消|付款|支付|确认收货|收货|发货).*"))
            return UNSUPPORTED;
        if (text.matches(".*(多少钱|多少元|金额|总价|价格|花了多少|付了多少|要付多少|应付多少).*")) return ORDER_AMOUNT;
        if (text.matches(".*(时间|什么时候|何时|几点|哪天|几号|多久|啥时候).*")) return ORDER_TIME;
        if (text.matches(".*(能做什么|可以做什么|操作|怎么办|下一步|怎么|可以|能不能|还能|能否|能取消|确认收货|撤销|库存).*"))
            return ORDER_ACTION;
        if (text.matches(".*(状态|进度|付款|支付|发货|发出|发了|发没发|收货|完成|取消|到哪|查单).*")) return ORDER_STATUS;
        return CLARIFY;
    }

    private Event event(String text, Header h) {
        if (text.contains("取消")) return new Event("CANCELLED", h.cancelledAt());
        if (text.matches(".*(发货|发出|发的货|发了货).*")) return new Event("SHIPPED", h.shippedAt());
        if (text.matches(".*(收货|完成).*")) return new Event("COMPLETED", h.completedAt());
        if (text.matches(".*(支付|付款|付的款|付钱).*")) return new Event("PAID", h.paidAt());
        if (text.matches(".*(创建|下单|下的单|提交).*")) return new Event("CREATED", h.createdAt());
        return null;
    }

    private OrderReply answer(Intent intent, Facts facts, Event event, String text) {
        if (intent == ORDER_TIME && event == null) intent = CLARIFY;
        String status = switch (facts.status()) {
            case PENDING_PAYMENT -> "待付款";
            case PENDING_SHIPMENT -> "已模拟付款，等待管理员发货";
            case SHIPPED -> "已发货，待收货";
            case COMPLETED -> "已确认收货，订单已完成";
            case CANCELLED -> "已取消，库存已恢复";
        };
        String answer = switch (intent) {
            case ORDER_AMOUNT -> "这笔订单的金额为 ¥" + facts.amount() + "。";
            case ORDER_TIME -> event.time() == null
                    ? "当前" + status + "，没有对应的事件记录，无法提供该时间。"
                    : switch (event.type()) {
                        case "CREATED" -> "下单";
                        case "PAID" -> "模拟付款";
                        case "SHIPPED" -> "发货";
                        case "COMPLETED" -> "确认收货";
                        default -> "取消";
                    } + "时间（北京时间）为 " + event.time().substring(0, 19).replace('T', ' ') + "。";
            case ORDER_ACTION -> "这笔订单" + status + "。" + switch (facts.status()) {
                case PENDING_PAYMENT -> "可在详情页模拟支付或取消订单。取消成功后恢复库存。";
                case PENDING_SHIPMENT -> "请等待管理员发货，当前无法取消或确认收货。";
                case SHIPPED -> "收到商品后可在详情页确认收货，不能取消。";
                case COMPLETED, CANCELLED -> "已无可用的交易操作。";
            };
            case ORDER_STATUS -> "这笔订单" + status + "。";
            case UNSUPPORTED -> "客服仅能查询当前订单的状态、金额、记录时间和可用操作，无法代办交易或提供其他信息。";
            default -> "想了解这笔订单的状态、金额、可用操作，还是某个具体时间？";
        };
        List<Evidence> evidence = List.of();
        if (intent == ORDER_ACTION || (facts.status() == State.CANCELLED && (intent == ORDER_STATUS
                || intent == ORDER_TIME && event.time() == null))) {
            String key = facts.status() == State.CANCELLED ? "ORDER_RESTORE"
                    : text.contains("取消") || facts.status() == State.PENDING_PAYMENT ? "ORDER_CANCEL"
                    : facts.status() == State.SHIPPED ? "ORDER_RECEIVE" : "ORDER_STATE";
            var rule = knowledge.entries().get(key);
            if (rule == null) throw unavailable();
            evidence = List.of(new Evidence(rule.id(), rule.title()));
        }
        return new OrderReply(answer, intent, null, evidence, EXAMPLES, "ORDER_DETAIL", "LOCAL", facts);
    }

    private ApiException unavailable() {
        return new ApiException(50302, "订单咨询暂时不可用");
    }
}
