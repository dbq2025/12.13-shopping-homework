package com.campus.mall.statistics;

import com.campus.mall.common.*;
import com.campus.mall.statistics.StatisticsMapper.*;
import java.math.*;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/statistics")
public record StatisticsController(StatisticsMapper mapper) {
    public record Share(String categoryId,String categoryName,long orderCount,BigDecimal ratio) {}

    private int year(String value) {
        if(!value.matches("[1-9][0-9]{3}")) throw ApiException.invalid();
        return Integer.parseInt(value);
    }

    @GetMapping("/monthly-sales")
    public Result<List<Monthly>> monthly(@RequestParam String year) {
        List<Monthly> months=new ArrayList<>();
        for(int i=1;i<=12;i++) months.add(new Monthly(i,0));
        for(Monthly row:mapper.months(year(year))) months.set(row.month()-1,row);
        return Result.ok(months);
    }

    @GetMapping("/category-orders")
    public Result<List<Share>> categories(@RequestParam String year) {
        var rows=mapper.categories(year(year));
        long total=rows.stream().mapToLong(Category::orderCount).sum();
        return Result.ok(rows.stream().map(c->new Share(c.categoryId(),c.categoryName(),c.orderCount(),
                BigDecimal.valueOf(c.orderCount()).divide(BigDecimal.valueOf(total),4,RoundingMode.HALF_UP))).toList());
    }
}
