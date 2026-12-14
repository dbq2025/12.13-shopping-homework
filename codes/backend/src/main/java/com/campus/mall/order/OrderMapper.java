package com.campus.mall.order;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.mall.order.Orders.*;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OrderMapper {
    Long existing(String user,String request);
    void insert(String user,Submit body,String number,String amount);
    long lastId();
    Header header(Long id,String user);
    Page<Summary> page(Page<Summary> page,String user,State status,String number);
    int transition(long id,String user,State from,State to);
}
