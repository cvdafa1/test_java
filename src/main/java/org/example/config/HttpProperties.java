package org.example.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * RestClient 相关配置（对应 application.yml 中的 app.http.*）
 * <p>
 * 这些值原本在手写配置类里硬编码，抽到配置后再由 {@link RestClientConfig} 读取。
 */
@Data
@Component
@ConfigurationProperties(prefix = "app.http")
public class HttpProperties {

    /** 第三方服务基础 URL，末尾不带斜杠 */
    private String baseUrl;

    /** 连接超时（毫秒），默认 5 秒 */
    private Long connectTimeout = 5000L;

    /** 读取超时（毫秒），默认 10 秒 */
    private Long readTimeout = 10000L;

    /** 是否打印请求日志，默认开启；生产环境可关闭 */
    private Boolean logRequest = true;
}
