package com.campus.mall.order;

import com.campus.mall.common.*;
import com.campus.mall.order.Orders.*;
import com.campus.mall.security.Sessions.Principal;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public record OrderController(OrderService service,Checkout checkout,OrderActions actions) {
    @PostMapping("/{id}/pay")
    public Result<Detail> pay(@AuthenticationPrincipal Principal p,@PathVariable long id) {
        return Result.ok(actions.move(p.user().id(),id,State.PENDING_SHIPMENT));
    }

    @PostMapping("/{id}/cancel")
    public Result<Detail> cancel(@AuthenticationPrincipal Principal p,@PathVariable long id) {
        return Result.ok(actions.move(p.user().id(),id,State.CANCELLED));
    }

    @PostMapping("/{id}/receive")
    public Result<Detail> receive(@AuthenticationPrincipal Principal p,@PathVariable long id) {
        return Result.ok(actions.move(p.user().id(),id,State.COMPLETED));
    }

    @PostMapping("/preview")
    public Result<Quote> preview(@AuthenticationPrincipal Principal p,@RequestBody @Valid Selection selection) {
        return Result.ok(checkout.preview(p.user().id(),selection));
    }

    @PostMapping
    public Result<Detail> submit(@AuthenticationPrincipal Principal p,@RequestBody @Valid Submit body) {
        return Result.ok(service.submit(p.user().id(),body));
    }

    @GetMapping
    public Result<Paging<Summary>> list(@AuthenticationPrincipal Principal p,
            @RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="20") int size,
            @RequestParam(required=false) State status) {
        return Result.ok(service.page(p.user().id(),page,size,status,null));
    }

    @GetMapping("/{id}")
    public Result<Detail> detail(@AuthenticationPrincipal Principal p,@PathVariable long id) {
        return Result.ok(service.detail(p.user().id(),id));
    }
}
