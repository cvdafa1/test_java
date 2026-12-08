package org.example.DTO;


import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Set;

@Data
public abstract class PageQuery {

    private static final int MAX_SIZE = 100;

    @Schema(description = "页码，从 0 开始", example = "0")
    private Integer page = 0;

    @Schema(description = "每页条数，最大 100", example = "10")
    private Integer size = 10;

    @Schema(description = "排序字段，必须是允许值之一", example = "createTime")
    private String sort;

    @Schema(description = "排序方向 asc / desc", example = "desc")
    private String direction = "desc";

    /** 子类实现：返回该接口允许排序的字段白名单 */
    protected abstract Set<String> allowedSortFields();

    /** 子类可覆盖：默认排序字段 */
    protected String defaultSortField() {
        return "createTime";
    }

    /** 统一转成 Pageable，含校验 + 兜底 */
    public Pageable toPageable() {
        int p = (page == null || page < 0) ? 0 : page;
        int s = (size == null || size <= 0) ? 10 : Math.min(size, MAX_SIZE);

        String field = (sort == null || sort.isBlank()) ? defaultSortField() : sort.trim();
        Set<String> allowed = allowedSortFields();
        if (allowed == null || !allowed.contains(field)) {
            throw new IllegalArgumentException(
                    "不支持的排序字段: " + field + "，允许值: " + allowed);
        }

        Sort.Direction dir;
        try {
            dir = Sort.Direction.fromString(direction == null ? "desc" : direction);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("排序方向只能是 asc 或 desc");
        }

        return PageRequest.of(p, s, Sort.by(dir, field));
    }
}
