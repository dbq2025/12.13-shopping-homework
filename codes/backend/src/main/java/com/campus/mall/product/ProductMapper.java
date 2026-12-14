package com.campus.mall.product;

import com.campus.mall.common.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.mall.product.Catalog.*;
import java.math.BigDecimal;

@org.apache.ibatis.annotations.Mapper
public interface ProductMapper {
    Page<Card> page(Page<Card> page,String keyword,Long category,BigDecimal low,BigDecimal high,Status status);
    List<Card> latest(boolean banners);
    Card card(long id);
    Extra extra(long id);
    Long lock(long id);
    void insert(Input input,String images);
    long lastId();
    void update(long id,Input input,String images);
    int status(Set<Long> ids,Status status);
    void delete(long id);
}
