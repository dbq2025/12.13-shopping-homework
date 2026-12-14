package com.campus.mall.statistics;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface StatisticsMapper {
    record Monthly(int month,long quantity) {}
    record Category(String categoryId,String categoryName,long orderCount) {}
    List<Monthly> months(int year);
    List<Category> categories(int year);
}
