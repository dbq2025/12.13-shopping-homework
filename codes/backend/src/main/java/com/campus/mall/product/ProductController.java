package com.campus.mall.product;

import com.campus.mall.common.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

import com.campus.mall.product.Catalog.*;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public record ProductController(ProductService service) {
    @GetMapping("/admin/products")
    public Result<Paging<Card>> adminList(Filter filter) { return Result.ok(service.list(filter,true)); }

    @GetMapping("/admin/products/{id}")
    public Result<Detail> adminDetail(@PathVariable long id) { return Result.ok(service.detail(id,true)); }

    @PostMapping("/admin/products")
    public Result<Detail> create(@Valid @RequestBody Input input) { return Result.ok(service.save(null,input)); }

    @PutMapping("/admin/products/{id}")
    public Result<Detail> update(@PathVariable long id,@Valid @RequestBody Input input) {
        return Result.ok(service.save(id,input));
    }

    @PatchMapping("/admin/products/status")
    public Result<Map<String,Integer>> status(@Valid @RequestBody Batch batch) {
        return Result.ok(Map.of("updated",service.change(batch)));
    }

    @DeleteMapping("/admin/products/{id}")
    public Result<Void> delete(@PathVariable long id) {
        service.delete(id);
        return Result.ok(null);
    }

    @GetMapping("/products")
    public Result<Paging<Card>> list(Filter filter) { return Result.ok(service.list(filter,false)); }

    @GetMapping("/products/{id}")
    public Result<Detail> detail(@PathVariable long id) { return Result.ok(service.detail(id,false)); }

    @GetMapping("/home")
    public Result<?> home() { return Result.ok(service.home()); }
}
