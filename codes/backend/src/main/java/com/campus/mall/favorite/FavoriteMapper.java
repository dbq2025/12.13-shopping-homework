package com.campus.mall.favorite;

import com.campus.mall.common.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.mall.product.Catalog.Card;

@org.apache.ibatis.annotations.Mapper
public interface FavoriteMapper {
    Page<Card> list(Page<Card> page,String user);
    boolean has(String user,long id);
    void add(String user,long id);
    void remove(String user,long id);
}
