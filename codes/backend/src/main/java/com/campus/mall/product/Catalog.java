package com.campus.mall.product;

import com.campus.mall.common.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class Catalog {
    public enum Status { ON_SALE, OFF_SALE }
    public record Sku(@Pattern(regexp="[1-9][0-9]*") String id,
            @NotBlank @Size(max=64) String color,@NotBlank @Size(max=64) String model,
            @NotNull @Pattern(regexp="[0-9]{1,10}[.][0-9]{2}") String price,@NotNull @Min(0) Integer stock) {}
    public record Input(@NotNull @Pattern(regexp="[1-9][0-9]*") String categoryId,
            @NotBlank @Size(max=200) String name,@NotNull String description,
            @NotBlank String cover,@NotNull List<String> images,@NotNull Boolean recommended,
            @NotNull Status status,@NotEmpty List<@NotNull @Valid Sku> skus) {}
    public record Batch(@NotEmpty List<@NotNull @Pattern(regexp="[1-9][0-9]*") String> ids,@NotNull Status status) {}
    public record Card(String id,String name,String categoryId,String categoryName,String cover,
                       String minPrice,Status status,boolean recommended) {}
    public record Detail(@com.fasterxml.jackson.annotation.JsonUnwrapped Card card,
                         String description,List<String> images,List<Sku> skus) {}
    public record Extra(String description,String images) {}
    public record Filter(Integer page,Integer size,String keyword,String categoryId,
                         String minPrice,String maxPrice,Status status) {
        public int number(){return page==null?1:page;}
        public int limit(){return size==null?20:size;}
        public BigDecimal money(String s) {
            if(s==null) return null;
            if(!s.matches("[0-9]{1,10}[.][0-9]{2}")) throw ApiException.invalid();
            return new BigDecimal(s);
        }
    }
    public static long id(String value) {
        try {
            if(value.matches("[1-9][0-9]*")) return Long.parseLong(value);
        } catch(NumberFormatException ignored) {}
        throw ApiException.invalid();
    }
}
