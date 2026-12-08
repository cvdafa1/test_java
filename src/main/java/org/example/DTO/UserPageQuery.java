package org.example.DTO;


import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Set;

@Data
@EqualsAndHashCode(callSuper = true)
public class UserPageQuery extends PageQuery {
    @Schema(description = "用户名模糊查询", example = "")
    private String username;

    @Schema(description = "邮箱模糊查询" , example = "")
    private String email;

    @Schema(description = "状态精准查询" , example = "")
    private String status;

    @Override
    protected Set<String> allowedSortFields() {
        return Set.of("userNo" ,"createTime");
    }

    @Override
    protected String defaultSortField() {
        return "createTime";
    }
}
