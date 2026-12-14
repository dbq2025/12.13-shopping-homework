package com.campus.mall.order;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public final class Orders {
    public enum Source { DIRECT,CART }
    public enum State { PENDING_PAYMENT,PENDING_SHIPMENT,SHIPPED,COMPLETED,CANCELLED }
    public record Selection(@NotNull Source source,String skuId,Integer quantity,List<String> cartItemIds) {}
    public record Expected(@NotBlank String skuId,@Positive int quantity,
                           @NotNull @Pattern(regexp="[0-9]{1,10}[.][0-9]{2}") String unitPrice) {}
    public record Submit(@NotNull Source source,String skuId,Integer quantity,List<String> cartItemIds,
                         @NotBlank @Size(max=128) String receiver,@NotBlank @Size(max=64) String phone,
                         @NotBlank @Size(max=16000) String address,
                         @NotNull @Pattern(regexp="[a-fA-F0-9]{8}(-[a-fA-F0-9]{4}){3}-[a-fA-F0-9]{12}") String requestId,
                         @NotEmpty List<@NotNull @Valid Expected> expectedItems) {
        Selection selection() { return new Selection(source,skuId,quantity,cartItemIds); }
    }
    public record Line(String skuId,String productName,String categoryId,String categoryName,String color,
                       String model,String unitPrice,int quantity,String subtotal) {
        Expected expected() { return new Expected(skuId,quantity,unitPrice); }
    }
    public record Quote(List<Line> items,String amount) {}
    public record Summary(String id,String orderNo,String userId,State status,String amount,String createdAt) {}
    public record Header(String id,String orderNo,String userId,State status,String amount,String createdAt,
                         String receiver,String phone,String address,String paidAt,String shippedAt,
                         String completedAt,String cancelledAt) {}
    public record Detail(@JsonUnwrapped Header header,List<Line> items) {}
}
