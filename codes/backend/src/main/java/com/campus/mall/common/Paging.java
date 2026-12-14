package com.campus.mall.common;

import com.campus.mall.common.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

public record Paging<T>(List<T> records,long total,long page,long size) {
    public static <T> Page<T> request(int page,int size) {
        if(page<1 || size<1 || size>100) throw ApiException.invalid();
        return new Page<>(page,size);
    }

    public static <T> Paging<T> of(Page<T> p) {
        return new Paging<>(p.getRecords(),p.getTotal(),p.getCurrent(),p.getSize());
    }

    public static <T> T required(T value) {
        if(value==null) throw new ApiException(40401,"资源不存在");
        return value;
    }
}
