package com.campus.mall.favorite;

import com.campus.mall.common.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

import com.campus.mall.product.Catalog.*;
import com.campus.mall.security.Sessions.Principal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

@RestController
@RequestMapping("/api/favorites")
public record FavoriteController(FavoriteService service) {
    @GetMapping
    public Result<Paging<Card>> list(@AuthenticationPrincipal Principal principal,
            @RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="20") int size) {
        return Result.ok(service.list(principal.user().id(),page,size));
    }

    @GetMapping("/{id}")
    public Result<Map<String,Boolean>> has(@AuthenticationPrincipal Principal principal,@PathVariable long id) {
        return Result.ok(Map.of("favorited",service.has(principal.user().id(),id)));
    }

    @PutMapping("/{id}")
    public Result<Map<String,Boolean>> add(@AuthenticationPrincipal Principal principal,@PathVariable long id) {
        service.add(principal.user().id(),id);
        return Result.ok(Map.of("favorited",true));
    }

    @DeleteMapping("/{id}")
    public Result<Map<String,Boolean>> remove(@AuthenticationPrincipal Principal principal,@PathVariable long id) {
        service.remove(principal.user().id(),id);
        return Result.ok(Map.of("favorited",false));
    }
}
