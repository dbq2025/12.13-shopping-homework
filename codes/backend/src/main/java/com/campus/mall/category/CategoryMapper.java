package com.campus.mall.category;

import com.campus.mall.common.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

@org.apache.ibatis.annotations.Mapper
public interface CategoryMapper {
    record Category(String id,String name,int sort) {}
    Page<Category> page(Page<Category> page,String keyword);
    List<Category> all();
    Category get(long id);
    void insert(String name,int sort);
    Category named(String name);
    int update(long id,String name,int sort);
    int delete(long id);
}
