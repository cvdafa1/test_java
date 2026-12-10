package org.example.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * RestClient 配置类
 * <p>
 * 把 RestClient 配置为单例 Bean，统一管理基础 URL、超时时间与全局拦截器，
 * 避免每次请求重复创建实例。业务代码注入这个 Bean 即可。
 *
 * @see org.example.utils.RestClientUtil 在此基础上提供的通用调用封装
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class RestClientConfig {

    private final HttpProperties httpProperties;

    @Bean
    public RestClient restClient() {
        // 配置超时时间（防止外部接口卡死）
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(httpProperties.getConnectTimeout()));
        factory.setReadTimeout(Duration.ofMillis(httpProperties.getReadTimeout()));

        RestClient.Builder builder = RestClient.builder()
                .requestFactory(factory)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);

        // baseUrl 为空时不设置，保持相对路径调用的灵活性
        if (httpProperties.getBaseUrl() != null && !httpProperties.getBaseUrl().isBlank()) {
            builder.baseUrl(httpProperties.getBaseUrl());
        }

        // 全局拦截器：统一打印日志（不在此处透传 Token，避免把本服务令牌泄露给第三方）
        if (Boolean.TRUE.equals(httpProperties.getLogRequest())) {
            builder.requestInterceptor((request, body, execution) -> {
                log.info("发送外部请求: {} {}", request.getMethod(), request.getURI());
                return execution.execute(request, body);
            });
        }

        return builder.build();
    }
}
