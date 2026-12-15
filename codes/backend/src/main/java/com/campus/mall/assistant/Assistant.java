package com.campus.mall.assistant;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public final class Assistant {
    public enum Intent { SEARCH, REFINE, PRICE, STOCK, DETAIL, CLARIFY, UNSUPPORTED }
    public enum Attribute { ANC, BLUETOOTH, BATTERY_LIFE, SILENT, REFRESH_RATE, GENERAL }

    static final String ID = "[1-9][0-9]{0,18}";
    static final String MONEY = "[0-9]{1,10}[.][0-9]{2}";

    public record Reference(@NotNull @Pattern(regexp=ID) String productId,
                            @NotNull @Pattern(regexp=ID) String skuId) {}

    public record Context(@Pattern(regexp=ID) String categoryId, @Size(max=64) String keyword,
                          @Pattern(regexp=MONEY) String minPrice, @Pattern(regexp=MONEY) String maxPrice,
                          @Size(max=64) String color, @Size(max=64) String model,
                          @NotNull @Size(max=3) List<@NotNull @Valid Reference> references,
                          @Valid Reference focus) {
        static final Context EMPTY = new Context(null,null,null,null,null,null,List.of(),null);

        Context focusOn(Reference item) {
            return new Context(categoryId,keyword,minPrice,maxPrice,color,model,references,item);
        }
    }

    public record Request(@NotBlank @Size(max=300) String message, @Valid Context context,
                          @Pattern(regexp=ID) String currentProductId,
                          @Pattern(regexp=ID) String currentSkuId) {
        public Request {
            if (message != null) message = message.strip();
            if (context == null) context = Context.EMPTY;
        }
    }

    public record Product(String id, String name, String categoryId, String categoryName, String cover,
                          String skuId, String color, String model, String price, int stock) {
        Reference reference() { return new Reference(id,skuId); }
    }

    public record Reply(String answer, String mode, Intent intent, List<Product> products, Context context) {}
}
