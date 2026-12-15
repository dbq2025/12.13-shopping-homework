package com.campus.mall.assistant;

import com.campus.mall.assistant.Assistant.*;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;

@Mapper
public interface AssistantMapper {
    List<Product> find(Context filters, String number, String productId, String skuId, boolean includeEmpty, String evidence);
    String mentionedName(String message);
    String description(String productId);
}
