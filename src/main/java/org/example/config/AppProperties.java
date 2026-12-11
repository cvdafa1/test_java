package org.example.config;

import jakarta.persistence.SecondaryTable;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Data
@Component
@ConfigurationProperties(prefix = "app")
public class AppProperties {
    private String name;
    private String version;
    private String uploadDir;   // 自动映射 app.upload-dir（松弛绑定）
    private Set<String> uploadAllowed = new HashSet<>();
}
