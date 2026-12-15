package com.campus.mall.assistant;

import com.campus.mall.assistant.Assistant.*;
import com.campus.mall.assistant.AssistantRules.Query;
import com.campus.mall.category.CategoryMapper;
import com.campus.mall.common.ApiException;
import com.campus.mall.product.Catalog;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.List;

import static com.campus.mall.assistant.Assistant.Intent.*;

@Service
public record AssistantService(AssistantMapper mapper, CategoryMapper categories, AssistantModelClient model) {
    public Reply chat(Request request, boolean allowModel) {
        validate(request);
        try {
            var options = categories.all();
            Query local = AssistantRules.parse(request,options,mapper);
            Query parsed = allowModel && local.intent()!=UNSUPPORTED ? model.parse(request,options,local) : null;
            Query query = parsed==null ? local : parsed;
            Reply result = switch (query.intent()) {
                case SEARCH, REFINE -> search(query,request.context());
                case PRICE, STOCK, DETAIL -> consult(request,query);
                case UNSUPPORTED -> reply(UNSUPPORTED,"我只能帮你查询商城商品、价格和库存。",request.context());
                case CLARIFY -> clarify(request.context());
            };
            return parsed==null ? result : new Reply(result.answer(),"MODEL",result.intent(),result.products(),result.context());
        } catch (DataAccessException e) {
            throw new ApiException(50301,"商品数据暂时不可用，请稍后再试");
        }
    }

    private void validate(Request r) {
        Context c = r.context();
        if (r.currentProductId()!=null) Catalog.id(r.currentProductId());
        if (r.currentSkuId()!=null) {
            if (r.currentProductId()==null) throw ApiException.invalid();
            Catalog.id(r.currentSkuId());
        }
        if (c.categoryId()!=null) Catalog.id(c.categoryId());
        if (c.minPrice()!=null && c.maxPrice()!=null &&
                new BigDecimal(c.minPrice()).compareTo(new BigDecimal(c.maxPrice()))>0)
            throw ApiException.invalid();
        for (Reference ref : c.references()) validate(ref);
        if (c.focus()!=null) validate(c.focus());
    }

    private void validate(Reference ref) {
        Catalog.id(ref.productId());
        Catalog.id(ref.skuId());
    }

    private Reply reply(Intent intent, String answer, Context context, Product... products) {
        return new Reply(answer,"LOCAL",intent,List.of(products),context);
    }

    private Reply clarify(Context old) {
        return reply(CLARIFY,"请补充或核对商品、预算或规格，例如“200 元以内的黑色耳机”。",old);
    }

    private List<Product> find(Context filters, String id, String sku) {
        return mapper.find(filters,AssistantRules.number(filters.keyword()),id,sku,true,null);
    }

    private Reply search(Query query, Context old) {
        Context f = query.merged(old);
        String term = query.attribute()==Attribute.GENERAL ? null : AssistantRules.evidence(query.attribute());
        List<Product> rows = mapper.find(f,AssistantRules.number(f.keyword()),null,null,false,term);
        var next = new Context(f.categoryId(),f.keyword(),f.minPrice(),f.maxPrice(),f.color(),f.model(),
                rows.stream().map(Product::reference).toList(),null);
        String message = rows.isEmpty() ? "暂无符合条件的有货商品，可以调整预算或规格。"
                : "以下是符合条件的有货商品，共展示 " + rows.size() + " 款。";
        if (term!=null) message = rows.isEmpty() ? "根据现有商品资料无法确认有符合"+term+"要求的商品。"
                : "以下商品资料明确提到支持"+term+"。继续筛选时请再次说明该属性。";
        return new Reply(message,"LOCAL",query.intent(),rows,next);
    }

    private Reply consult(Request request, Query query) {
        Context old = request.context(), f = query.filters();
        int index = query.index();
        if (index<0 || index>old.references().size())
            return reply(CLARIFY,"上一组推荐没有这个编号，请重新选择。",old);

        // 详情页只在没有明确指代时参与定位，不能覆盖“第二款”。
        Reference target;
        if (f.keyword()!=null) {
            List<Product> named = find(f,null,null);
            if (named.size()!=1) return clarify(old);
            target = named.get(0).reference();
            if (index>0 && !target.productId().equals(old.references().get(index-1).productId()))
                return clarify(old);
        } else if (index>0) target = old.references().get(index-1);
        else if (request.currentProductId()!=null)
            target = new Reference(request.currentProductId(),request.currentSkuId());
        else if (old.focus()!=null) target = old.focus();
        else if (old.references().size()==1) target = old.references().get(0);
        else return clarify(old);

        List<Product> selected = find(Context.EMPTY,target.productId(),target.skuId());
        if (selected.isEmpty())
            return reply(CLARIFY,"该商品或规格已不可用，请重新选择。",old.focusOn(null));
        Product product = selected.get(0);
        if (f.categoryId()!=null && !f.categoryId().equals(product.categoryId())) return clarify(old);
        // 更换颜色时只使用本轮的规格要求，黑色 Pro 不能限制白色标准版。
        if (f.color()!=null || f.model()!=null || f.minPrice()!=null || f.maxPrice()!=null) {
            List<Product> variants = find(f,target.productId(),null);
            if (variants.isEmpty()) return reply(query.intent(),"该商品没有符合条件的有效规格。",old);
            product = variants.get(0);
        }
        Context next = old.focusOn(product.reference());
        if (query.intent()==DETAIL) {
            String description = mapper.description(product.id());
            if (description==null) return reply(CLARIFY,"该商品已不可用，请重新选择。",old.focusOn(null));
            String term = AssistantRules.evidence(query.attribute());
            String answer = description.isBlank() || !description.contains(term)
                    ? product.name()+" 的商品资料未提供"+term+"信息，目前无法确认。"
                    : product.name()+" 的商品介绍为“"+description+"”。";
            return reply(DETAIL,answer,next);
        }
        String label = product.name()+" "+product.color()+" "+product.model()+"，价格 ¥"+product.price();
        if (product.stock()==0) return reply(query.intent(),label+"，暂时缺货。",next);
        return reply(query.intent(),label+"，库存 "+product.stock()+" 件。",next,product);
    }
}
