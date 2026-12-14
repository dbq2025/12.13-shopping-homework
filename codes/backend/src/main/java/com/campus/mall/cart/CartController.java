package com.campus.mall.cart;

import com.campus.mall.cart.CartMapper.Item;
import com.campus.mall.cart.CartService.Change;
import com.campus.mall.common.*;
import com.campus.mall.product.Catalog;
import com.campus.mall.security.Sessions.Principal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart/items")
public record CartController(CartService service) {
    record Add(@NotBlank String skuId,@NotNull @Positive Integer quantity) {}
    record Edit(Integer quantity,Boolean selected) {}
    record Batch(@NotEmpty List<Change> items) {}

    @GetMapping
    public Result<List<Item>> list(@AuthenticationPrincipal Principal p) {
        return Result.ok(service.list(p.user().id()));
    }

    @PostMapping
    public Result<Item> add(@AuthenticationPrincipal Principal p,@Valid @RequestBody Add body) {
        return Result.ok(service.add(p.user().id(),Catalog.id(body.skuId()),body.quantity()));
    }

    @PatchMapping("/{id}")
    public Result<Item> edit(@AuthenticationPrincipal Principal p,@PathVariable long id,@RequestBody Edit body) {
        var change=new Change(Long.toString(id),body.quantity(),body.selected());
        return Result.ok(service.change(p.user().id(),List.of(change)).stream()
                .filter(i->i.id().equals(change.id())).findFirst().orElseThrow());
    }

    @PatchMapping
    public Result<List<Item>> batch(@AuthenticationPrincipal Principal p,@Valid @RequestBody Batch body) {
        return Result.ok(service.change(p.user().id(),body.items()));
    }

    @DeleteMapping("/{id}")
    public Result<Void> remove(@AuthenticationPrincipal Principal p,@PathVariable long id) {
        service.remove(p.user().id(),id);
        return Result.ok(null);
    }

    @DeleteMapping
    public Result<Void> clear(@AuthenticationPrincipal Principal p,@RequestParam String confirm) {
        if(!"true".equals(confirm)) throw ApiException.invalid();
        service.remove(p.user().id(),null);
        return Result.ok(null);
    }
}
