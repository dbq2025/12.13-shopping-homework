package com.campus.mall.order;

import com.campus.mall.order.Orders.Line;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OrderItemMapper {
    record Offer(String name,String categoryId,String categoryName,String color,String model,String price,int stock) {}
    Offer offer(long sku);
    int deduct(long sku,int quantity);
    void restore(@org.apache.ibatis.annotations.Param("item") Line item);
    void insert(long id,Line item);
    List<Line> lines(long id);
}
