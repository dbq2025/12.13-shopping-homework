package com.campus.mall.order;

import com.campus.mall.common.*;
import com.campus.mall.order.Orders.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/orders")
public record AdminOrderController(OrderService service,OrderActions actions) {
    @GetMapping
    public Result<Paging<Summary>> list(@RequestParam(defaultValue="1") int page,
            @RequestParam(defaultValue="20") int size,@RequestParam(required=false) State status,
            @RequestParam(required=false) String orderNo) {
        return Result.ok(service.page(null,page,size,status,orderNo));
    }

    @GetMapping("/{id}")
    public Result<Detail> detail(@PathVariable long id) {
        return Result.ok(service.detail(null,id));
    }

    @PostMapping("/{id}/ship")
    public Result<Detail> ship(@PathVariable long id) {
        return Result.ok(actions.move(null,id,State.SHIPPED));
    }

    @PostMapping("/{id}/cancel")
    public Result<Detail> cancel(@PathVariable long id) {
        return Result.ok(actions.move(null,id,State.CANCELLED));
    }
}
