package com.campus.mall.category;

import com.campus.mall.common.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

import com.campus.mall.category.CategoryMapper.Category;
import org.springframework.transaction.annotation.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

@RestController
@RequestMapping("/api")
public class CategoryController {
    private final CategoryMapper mapper;
    private final HomeCache cache;
    CategoryController(CategoryMapper mapper,HomeCache cache) {
        this.mapper=mapper;
        this.cache=cache;
    }
    record Input(@NotBlank @Size(max=80) String name,@NotNull Integer sort) {}

    @GetMapping("/categories")
    public Result<List<Category>> all() { return Result.ok(mapper.all()); }

    @GetMapping("/admin/categories")
    public Result<Paging<Category>> list(@RequestParam(defaultValue="1") int page,
            @RequestParam(defaultValue="20") int size,@RequestParam(defaultValue="") String keyword) {
        return Result.ok(Paging.of(mapper.page(Paging.request(page,size),keyword.strip())));
    }

    @GetMapping("/admin/categories/{id}")
    public Result<Category> get(@PathVariable long id) { return Result.ok(Paging.required(mapper.get(id))); }

    @PostMapping("/admin/categories")
    @Transactional
    public Result<Category> create(@Valid @RequestBody Input input) {
        mapper.insert(input.name.strip(),input.sort);
        cache.invalidate();
        return Result.ok(mapper.named(input.name.strip()));
    }

    @PutMapping("/admin/categories/{id}")
    @Transactional
    public Result<Category> update(@PathVariable long id,@Valid @RequestBody Input input) {
        mapper.update(id,input.name.strip(),input.sort);
        cache.invalidate();
        return get(id);
    }

    @DeleteMapping("/admin/categories/{id}")
    @Transactional
    public Result<Void> delete(@PathVariable long id) {
        if(mapper.delete(id)==0) throw new ApiException(40401,"分类不存在");
        cache.invalidate();
        return Result.ok(null);
    }
}
