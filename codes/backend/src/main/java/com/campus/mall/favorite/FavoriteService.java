package com.campus.mall.favorite;

import com.campus.mall.common.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

import com.campus.mall.product.ProductMapper;
import com.campus.mall.product.Catalog.*;
import org.springframework.transaction.annotation.Transactional;

@org.springframework.stereotype.Service
public class FavoriteService {
    private final FavoriteMapper mapper;
    private final ProductMapper products;

    FavoriteService(FavoriteMapper mapper,ProductMapper products) {
        this.mapper=mapper;
        this.products=products;
    }

    public Paging<Card> list(String user,int page,int size) {
        return Paging.of(mapper.list(Paging.request(page,size),user));
    }

    public boolean has(String user,long id) { return mapper.has(user,id); }

    @Transactional
    public void add(String user,long id) {
        Paging.required(products.lock(id));
        if(mapper.has(user,id)) return;
        if(Paging.required(products.card(id)).status()!=Status.ON_SALE)
            throw new ApiException(40902,"商品不可售");
        mapper.add(user,id);
    }

    public void remove(String user,long id) { mapper.remove(user,id); }
}
