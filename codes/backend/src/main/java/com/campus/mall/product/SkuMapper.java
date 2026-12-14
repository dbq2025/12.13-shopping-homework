package com.campus.mall.product;

import com.campus.mall.common.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

import com.campus.mall.product.Catalog.Sku;
import java.math.BigDecimal;

@org.apache.ibatis.annotations.Mapper
public interface SkuMapper {
    List<Sku> list(long id,boolean all);
    void disable(long id);
    void save(long id,Sku sku,BigDecimal price);
}
