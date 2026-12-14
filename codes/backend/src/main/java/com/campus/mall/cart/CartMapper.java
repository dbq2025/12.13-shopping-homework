package com.campus.mall.cart;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CartMapper {
    record Item(String id,String productId,String skuId,String name,String cover,String color,String model,
                String price,int stock,int quantity,boolean selected,boolean available) {}
    record Entry(long skuId,int quantity,boolean selected) {}
    List<Item> list(String user,Long id);
    Entry entry(String user,long id,boolean lock);
    Long product(long sku);
    Integer stock(long sku);
    void add(String user,long sku,int quantity);
    void change(String user,long id,Integer quantity,Boolean selected);
    int remove(String user,Long id);
}
