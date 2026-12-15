package com.campus.mall.assistant;

import com.campus.mall.assistant.Assistant.*;
import com.campus.mall.assistant.AssistantRules.Query;
import com.campus.mall.category.CategoryMapper;
import com.campus.mall.common.ApiException;
import com.campus.mall.product.Catalog;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.TimeUnit;

import static com.campus.mall.assistant.Assistant.Intent.*;

@Service
public record AssistantService(AssistantMapper mapper, CategoryMapper categories, AssistantModelClient model) {
    public Reply chat(Request request, boolean allowModel) {
        validate(request);
        try {
            var options = categories.all();
            Query local = AssistantRules.parse(request,options,mapper);
            long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(12);
            boolean parse=allowModel && local.intent()!=UNSUPPORTED && local.intent()!=COMPARE
                    && local.clear().isEmpty() && !AssistantRules.relative(request.message());
            Query parsed = parse ? model.parse(request,options,local) : null;
            Query query = parsed==null ? local : parsed;
            Reply result = switch (query.intent()) {
                case SEARCH, REFINE -> search(query,request);
                case COMPARE -> compare(request,query);
                case PRICE, STOCK, DETAIL -> consult(request,query);
                case UNSUPPORTED -> reply(UNSUPPORTED,"我只能帮你查询商城商品、价格和库存。",request.context());
                case CLARIFY -> clarify(request.context());
            };
            boolean explain=result.comparison()!=null || (result.intent()==SEARCH || result.intent()==REFINE)
                    && (result.context().scenario()!=null || request.message().contains("推荐"));
            String reason=allowModel && explain && (!parse || parsed!=null) && local.clear().isEmpty()
                    && !result.products().isEmpty() ? model.explain(result,deadline) : null;
            String mode=reason==null?"TEMPLATE":"MODEL";
            if (reason==null && explain && result.comparison()==null && !result.products().isEmpty()) {
                var first=result.products().get(0);
                reason="选购参考："+ProductFacts.explain(first,first.reasons().get(0));
            }
            return new Reply(reason==null ? result.answer() : result.answer()+"\n"+reason,
                    parsed==null?"LOCAL":"MODEL",result.intent(),result.products(),result.context(),
                    mode,result.comparison(),result.suggestions());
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
        if (r.compareReferences()!=null) r.compareReferences().forEach(this::validate);
        if (c.attributes().contains(Attribute.GENERAL) || new HashSet<>(c.attributes()).size()!=c.attributes().size())
            throw ApiException.invalid();
    }

    private void validate(Reference ref) {
        Catalog.id(ref.productId());
        Catalog.id(ref.skuId());
    }

    private Reply reply(Intent intent, String answer, Context context, Product... products) {
        return new Reply(answer,"LOCAL",intent,List.of(products),context);
    }

    private Reply clarify(Context old) {
        return new Reply("请补充或核对商品、预算或规格，例如“200 元以内的黑色耳机”。","LOCAL",
                CLARIFY,List.of(),old,"TEMPLATE",null,List.of("耳机","键盘","鼠标","显示器"));
    }

    private List<Product> find(Context filters, String id, String sku) {
        return mapper.find(filters,AssistantRules.number(filters.keyword()),id,sku,true);
    }

    private List<Product> candidates(Context f) {
        return ProductFacts.rank(mapper.find(f,AssistantRules.number(f.keyword()),null,null,false),f);
    }

    private Context limits(Context f,String min,String max,String color,String model,Sort sort) {
        return new Context(f.categoryId(),f.keyword(),min,max,color,model,List.of(),null,f.attributes(),f.scenario(),sort);
    }

    // 每种建议只松动一项，确认有货才显示，不改变当前筛选。
    private List<String> alternatives(Context f) {
        List<String> options=new ArrayList<>();
        if (f.color()!=null && !candidates(limits(f,f.minPrice(),f.maxPrice(),null,f.model(),f.sort())).isEmpty())
            options.add("不限颜色");
        if (f.model()!=null && !candidates(limits(f,f.minPrice(),f.maxPrice(),f.color(),null,f.sort())).isEmpty())
            options.add("不限型号");
        if (f.maxPrice()!=null) {
            var more=candidates(limits(f,f.minPrice(),null,f.color(),f.model(),Sort.CHEAP));
            if (!more.isEmpty()) options.add(f.minPrice()==null ? "预算"+more.get(0).price()+"元以内" :
                    f.minPrice()+"到"+more.get(0).price()+"元");
        }
        if (f.keyword()!=null && options.size()<3) {
            var other=new Context(f.categoryId(),null,f.minPrice(),f.maxPrice(),f.color(),f.model(),
                    List.of(),null,f.attributes(),f.scenario(),f.sort());
            if (f.categoryId()!=null && !candidates(other).isEmpty()) options.add("不限名称");
        }
        return options;
    }

    private Reply search(Query query, Request request) {
        var old=request.context();
        Context f=query.merged(old);
        if (f.categoryId()==null && f.keyword()==null)
            return new Reply("你主要想买哪类数码产品？","LOCAL",CLARIFY,List.of(),f,"TEMPLATE",null,
                    List.of("耳机","键盘","鼠标","显示器"));
        if (AssistantRules.relative(request.message())) {
            Reference ref=old.focus()!=null?old.focus():old.references().isEmpty()?null:old.references().get(0);
            if (ref==null) return clarify(old);
            var current=find(Context.EMPTY,ref.productId(),ref.skuId());
            if (current.isEmpty()) return clarify(old);
            var price=new BigDecimal(current.get(0).price());
            boolean up=request.message().contains("贵");
            BigDecimal edge=price.add(new BigDecimal(up?"0.01":"-0.01"));
            if (edge.signum()<0 || edge.precision()>12 || up && f.maxPrice()!=null && edge.compareTo(new BigDecimal(f.maxPrice()))>0
                    || !up && f.minPrice()!=null && edge.compareTo(new BigDecimal(f.minPrice()))<0)
                return reply(CLARIFY,"原预算内没有更多价格空间，可以先调整预算。",old);
            String min=up ? edge.max(new BigDecimal(f.minPrice()==null?"0":f.minPrice())).toPlainString() : f.minPrice();
            String max=up ? f.maxPrice() : f.maxPrice()==null?edge.toPlainString():edge.min(new BigDecimal(f.maxPrice())).toPlainString();
            f=limits(f,min,max,f.color(),f.model(),up?Sort.CHEAP:Sort.EXPENSIVE);
        }
        List<Product> rows=candidates(f);
        var next=new Context(f.categoryId(),f.keyword(),f.minPrice(),f.maxPrice(),f.color(),f.model(),
                rows.stream().map(Product::reference).toList(),null,f.attributes(),f.scenario(),f.sort());
        if (rows.isEmpty()) {
            var choices=alternatives(f);
            String message=f.attributes().isEmpty()?"暂无符合条件的有货商品。":"根据现有资料无法确认有符合全部要求的在售现货。";
            if (!choices.isEmpty()) message+="可单独调整以下条件，点击后重新查询。";
            return new Reply(message,"LOCAL",query.intent(),rows,next,"TEMPLATE",null,choices);
        }
        Product first=rows.get(0);
        String message=switch (f.sort()) {
            case CHEAP -> "按匹配规格价格从低到高排列。";
            case EXPENSIVE -> "按匹配规格价格从高到低排列。";
            case RECOMMENDED -> "优先匹配用途、商城推荐和资料完整度，同等条件下低价优先。";
        };
        if (f.scenario()!=null && rows.stream().noneMatch(p -> ProductFacts.matches(p,next.scenario())))
            message+="当前结果未标注"+f.scenario().label+"用途，仅供参考。";
        message+="\n首款 "+first.name()+" · "+first.color()+" "+first.model()+"，¥"+first.price()+"。";
        return new Reply(message,"LOCAL",query.intent(),rows,next);
    }

    private Reply compare(Request req,Query query) {
        var old=req.context();
        List<Reference> refs=new ArrayList<>();
        if (req.compareReferences()!=null) refs.addAll(req.compareReferences());
        else {
            if (req.message().matches(".*(这款|这个|当前).*") && req.currentProductId()!=null)
                refs.add(new Reference(req.currentProductId(),req.currentSkuId()));
            var targets=AssistantRules.targets(req.message());
            if (targets.size()>2) return clarify(old);
            for (var token:targets) {
                if (token.matches("(?i)s[0-9]+")) {
                    var found=find(new Context(null,token,null,null,query.filters().color(),query.filters().model(),List.of(),null),null,null);
                    if (found.size()!=1) return clarify(old);
                    refs.add(found.get(0).reference());
                } else {
                    int pos=switch(token) {case "1","一" -> 0; case "2","二","两" -> 1; case "3","三" -> 2; default -> -1;};
                    if (pos<0 || pos>=old.references().size()) return clarify(old);
                    refs.add(old.references().get(pos));
                }
            }
            if (refs.isEmpty() && old.references().size()==2) refs.addAll(old.references());
        }
        if (refs.size()!=2) return reply(CLARIFY,"请指定两款商品，例如“第一款和第二款对比”。",old);
        List<Product> pair=new ArrayList<>();
        for (var ref:refs) {
            var rows=find(Context.EMPTY,ref.productId(),ref.skuId());
            if (rows.isEmpty() || rows.get(0).stock()==0) return reply(CLARIFY,"对比商品已失效或缺货，请重新选择。",old);
            pair.add(rows.get(0));
        }
        Product a=pair.get(0),b=pair.get(1);
        if (a.skuId().equals(b.skuId()) || !a.categoryId().equals(b.categoryId()))
            return reply(CLARIFY,"请选择同一品类的两个不同规格。",old);
        var comparison=ProductFacts.compare(a,b);
        int diff=new BigDecimal(a.price()).compareTo(new BigDecimal(b.price()));
        String message=diff==0?"两款价格相同。":(diff<0?a:b).name()+" 的所选规格便宜 ¥"+comparison.difference()+"。";
        Scenario scene=query.filters().scenario()!=null?query.filters().scenario():old.scenario();
        if (ProductFacts.matches(a,scene)!=ProductFacts.matches(b,scene))
            message+="按"+scene.label+"用途，优先看"+(ProductFacts.matches(a,scene)?a:b).name()+"。";
        return new Reply(message,"LOCAL",COMPARE,pair,old,"TEMPLATE",comparison,List.of());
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
            String term=AssistantRules.evidence(query.attribute());
            String description=Objects.toString(product.description(),"");
            String fact=term.isEmpty()?description:ProductFacts.facts(product).get(term);
            if (fact==null && Arrays.stream(description.split("[。；;]")).anyMatch(s -> s.strip().equals("不支持"+term)))
                fact="不支持"+term;
            String answer=fact==null || fact.isBlank()?product.name()+" 的商品资料未提供"+term+"信息，目前无法确认。"
                    :product.name()+" 的商品资料显示："+fact;
            return reply(DETAIL,answer,next);
        }
        String label = product.name()+" "+product.color()+" "+product.model()+"，价格 ¥"+product.price();
        if (product.stock()==0) {
            var other=candidates(new Context(product.categoryId(),null,null,null,null,null,List.of(),null));
            return new Reply(label+"，暂时缺货。","LOCAL",query.intent(),List.of(),next,"TEMPLATE",null,
                    other.isEmpty()?List.of():List.of("重新看看"+product.categoryName()));
        }
        return reply(query.intent(),label+"，库存 "+product.stock()+" 件。",next,product);
    }
}
