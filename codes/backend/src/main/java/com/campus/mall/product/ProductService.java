package com.campus.mall.product;

import com.campus.mall.common.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

import com.campus.mall.product.Catalog.*;
import com.campus.mall.file.ImageStorage;
import com.campus.mall.category.CategoryMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.io.IOException;
import static com.campus.mall.common.Paging.required;

@org.springframework.stereotype.Service
@Transactional
public class ProductService {
    private final ProductMapper products;
    private final SkuMapper skus;
    private final CategoryMapper categories;
    private final ImageStorage files;
    private final ObjectMapper json;
    private final HomeCache cache;

    ProductService(ProductMapper products,SkuMapper skus,CategoryMapper categories,
                   ImageStorage files,ObjectMapper json,HomeCache cache) {
        this.products=products;
        this.skus=skus;
        this.categories=categories;
        this.files=files;
        this.json=json;
        this.cache=cache;
    }

    public Paging<Card> list(Filter f,boolean admin) {
        BigDecimal low=f.money(f.minPrice()), high=f.money(f.maxPrice());
        if(low!=null && high!=null && low.compareTo(high)>0) throw ApiException.invalid();
        return Paging.of(products.page(Paging.request(f.number(),f.limit()),
                f.keyword()==null?null:f.keyword().strip(),
                f.categoryId()==null?null:Catalog.id(f.categoryId()),low,high,admin?f.status():Status.ON_SALE));
    }

    public Detail detail(long id,boolean admin) {
        Card card=required(products.card(id));
        if(!admin && card.status()!=Status.ON_SALE) throw new ApiException(40401,"商品不存在");
        Extra extra=products.extra(id);
        try {
            return new Detail(card,extra.description(),Arrays.asList(json.readValue(extra.images(),String[].class)),skus.list(id,false));
        } catch(IOException e) { throw new IllegalStateException(e); }
    }

    public Detail save(Long id,Input input) {
        required(categories.get(Catalog.id(input.categoryId())));
        if(!files.exists(input.cover()) || !input.images().stream().allMatch(files::exists))
            throw ApiException.invalid();
        String images=json.valueToTree(input.images()).toString();
        if(id==null) {
            products.insert(input,images);
            id=products.lastId();
        } else {
            required(products.lock(id));
            products.update(id,input,images);
        }
        // 只停用旧行。相同组合通过唯一键恢复，保留未来购物车引用。
        Map<List<String>,String> old=new HashMap<>();
        for(Sku s:skus.list(id,true)) old.put(List.of(s.color(),s.model()),s.id());
        skus.disable(id);
        Set<List<String>> seen=new HashSet<>();
        for(Sku s:input.skus()) {
            var key=List.of(s.color(),s.model());
            if(!seen.add(key)) throw new ApiException(40901,"规格重复");
            BigDecimal price=new BigDecimal(s.price());
            if(price.signum()<=0 || s.id()!=null && !s.id().equals(old.get(key))) throw ApiException.invalid();
            skus.save(id,s,price);
        }
        cache.invalidate();
        return detail(id,true);
    }

    public int change(Batch batch) {
        Set<Long> ids=new TreeSet<>();
        for(String id:batch.ids()) ids.add(Catalog.id(id));
        for(long id:ids) required(products.lock(id));
        int updated=products.status(ids,batch.status());
        cache.invalidate();
        return updated;
    }

    public void delete(long id) {
        required(products.lock(id));
        products.delete(id);
        cache.invalidate();
    }

    public com.fasterxml.jackson.databind.JsonNode home() {
        String cached=cache.read();
        if(cached!=null) {
            try { return json.readTree(cached); }
            catch(IOException e) { throw new IllegalStateException(e); }
        }
        var value=json.valueToTree(Map.of("banners",products.latest(true),"products",products.latest(false)));
        cache.save(value.toString());
        return value;
    }
}
