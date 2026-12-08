package org.example.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Set;

@Data
@EqualsAndHashCode(callSuper = true)
public class FilePageQuery extends PageQuery {

    @Schema(description = "文件名模糊查询", example = "")
    private String fileName;

    @Schema(description = "原始文件名模糊查询" , example = "")
    private String originalName;

    @Override
    protected Set<String> allowedSortFields() {
        return Set.of("id", "fileName", "originalName", "createTime");
    }

    @Override
    protected String defaultSortField() {
        return "createTime";
    }
}
