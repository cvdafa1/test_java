package org.example.VO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FileVO {
    private Long id;
    private String fileName;
    private LocalDateTime CreateTime;
    private String originalName;
}
