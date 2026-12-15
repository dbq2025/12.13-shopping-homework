package com.campus.mall.assistant;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public final class Assistant {
    public enum Intent { SEARCH, REFINE, PRICE, STOCK, DETAIL, COMPARE, CLARIFY, UNSUPPORTED }
    public enum Attribute { ANC, BLUETOOTH, BATTERY_LIFE, SILENT, REFRESH_RATE, GENERAL }

    public enum Sort { RECOMMENDED, CHEAP, EXPENSIVE }
    public enum Scenario {
        STUDY("学习"), OFFICE("办公"), GAME("游戏"), COMMUTE("通勤");
        final String label;
        Scenario(String label) { this.label=label; }
    }

    static final String ID = "[1-9][0-9]{0,18}";
    static final String MONEY = "[0-9]{1,10}[.][0-9]{2}";

    public record Reference(@NotNull @Pattern(regexp=ID) String productId,
                            @NotNull @Pattern(regexp=ID) String skuId) {}

    public record Context(@Pattern(regexp=ID) String categoryId, @Size(max=64) String keyword,
                          @Pattern(regexp=MONEY) String minPrice, @Pattern(regexp=MONEY) String maxPrice,
                          @Size(max=64) String color, @Size(max=64) String model,
                          @NotNull @Size(max=3) List<@NotNull @Valid Reference> references,
                          @Valid Reference focus, @Size(max=5) List<@NotNull Attribute> attributes,
                          Scenario scenario, Sort sort) {
        public Context {
            if (attributes==null) attributes=List.of();
            if (sort==null) sort=Sort.RECOMMENDED;
        }
        Context(String categoryId,String keyword,String minPrice,String maxPrice,String color,String model,
                List<Reference> references,Reference focus) {
            this(categoryId,keyword,minPrice,maxPrice,color,model,references,focus,List.of(),null,null);
        }
        static final Context EMPTY = new Context(null,null,null,null,null,null,List.of(),null);

        Context focusOn(Reference item) {
            return new Context(categoryId,keyword,minPrice,maxPrice,color,model,references,item,attributes,scenario,sort);
        }
    }

    public record Request(@NotBlank @Size(max=300) String message, @Valid Context context,
                          @Pattern(regexp=ID) String currentProductId,
                          @Pattern(regexp=ID) String currentSkuId,
                          @Size(min=2,max=2) List<@NotNull @Valid Reference> compareReferences) {
        public Request(String message,Context context,String currentProductId,String currentSkuId) {
            this(message,context,currentProductId,currentSkuId,null);
        }
        public Request {
            if (message != null) message = message.strip();
            if (context == null) context = Context.EMPTY;
        }
    }

    public record Product(String id, String name, String categoryId, String categoryName, String cover,
                          String skuId, String color, String model, String price, int stock,
                          @JsonIgnore String description,@JsonIgnore boolean recommended) {
        @JsonProperty(access=JsonProperty.Access.READ_ONLY) public List<String> reasons() { return ProductFacts.reasons(this); }
        Reference reference() { return new Reference(id,skuId); }
    }

    public record Comparison(String difference, List<List<String>> rows) {}
    public record Reply(String answer, String mode, Intent intent, List<Product> products, Context context,
                        String answerMode, Comparison comparison, List<String> suggestions) {
        Reply(String answer,String mode,Intent intent,List<Product> products,Context context) {
            this(answer,mode,intent,products,context,"TEMPLATE",null,List.of());
        }
    }
}
