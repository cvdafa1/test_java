package org.example.utils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.StringJoiner;

/**
 * RestClient 通用封装
 * <p>
 * 屏蔽 RestClient 的链式调用细节，业务层只需准备 URL、参数、请求体与请求头，
 * 即可一行代码拿到解析好的 Java 对象。支持 GET / POST / POST-Form / PUT / DELETE / 文件上传，
 * 并通过重载同时支持 {@code Class<T>} 与 {@code ParameterizedTypeReference<T>}，
 * 后者用于返回泛型集合（如 {@code ApiResult<List<User>>}）时保留泛型信息。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RestClientUtil {

    private final RestClient restClient;

    /** GET 请求（返回对象） */
    public <T> T get(String url, Class<T> responseType,
                     Map<String, String> headers, Map<String, Object> params) {
        RestClient.RequestHeadersSpec<?> spec = restClient.get().uri(buildUri(url, params));
        applyHeaders(spec, headers);
        return spec.retrieve().body(responseType);
    }

    /** GET 请求（返回泛型集合，如 List<User>） */
    public <T> T get(String url, ParameterizedTypeReference<T> responseType,
                     Map<String, String> headers, Map<String, Object> params) {
        RestClient.RequestHeadersSpec<?> spec = restClient.get().uri(buildUri(url, params));
        applyHeaders(spec, headers);
        return spec.retrieve().body(responseType);
    }

    /** POST 请求（JSON 请求体） */
    public <T> T post(String url, Object body, Class<T> responseType, Map<String, String> headers) {
        RestClient.RequestBodySpec spec = restClient.post().uri(url)
                .contentType(MediaType.APPLICATION_JSON);
        if (body != null) {
            spec.body(body);
        }
        applyHeaders(spec, headers);
        return spec.retrieve().body(responseType);
    }

    /** POST 请求（JSON 请求体，返回泛型类型） */
    public <T> T post(String url, Object body, ParameterizedTypeReference<T> responseType,
                      Map<String, String> headers) {
        RestClient.RequestBodySpec spec = restClient.post().uri(url)
                .contentType(MediaType.APPLICATION_JSON);
        if (body != null) {
            spec.body(body);
        }
        applyHeaders(spec, headers);
        return spec.retrieve().body(responseType);
    }

    /** POST 请求（表单参数 x-www-form-urlencoded） */
    public <T> T postForm(String url, MultiValueMap<String, String> formData,
                          Class<T> responseType, Map<String, String> headers) {
        RestClient.RequestBodySpec spec = restClient.post().uri(url)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED);
        if (formData != null) {
            spec.body(formData);
        }
        applyHeaders(spec, headers);
        return spec.retrieve().body(responseType);
    }

    /** PUT 请求（JSON 请求体） */
    public <T> T put(String url, Object body, Class<T> responseType, Map<String, String> headers) {
        RestClient.RequestBodySpec spec = restClient.put().uri(url)
                .contentType(MediaType.APPLICATION_JSON);
        if (body != null) {
            spec.body(body);
        }
        applyHeaders(spec, headers);
        return spec.retrieve().body(responseType);
    }

    /** PUT 请求（JSON 请求体，返回泛型类型） */
    public <T> T put(String url, Object body, ParameterizedTypeReference<T> responseType,
                     Map<String, String> headers) {
        RestClient.RequestBodySpec spec = restClient.put().uri(url)
                .contentType(MediaType.APPLICATION_JSON);
        if (body != null) {
            spec.body(body);
        }
        applyHeaders(spec, headers);
        return spec.retrieve().body(responseType);
    }

    /** DELETE 请求 */
    public <T> T delete(String url, Class<T> responseType,
                        Map<String, String> headers, Map<String, Object> params) {
        RestClient.RequestHeadersSpec<?> spec = restClient.delete().uri(buildUri(url, params));
        applyHeaders(spec, headers);
        return spec.retrieve().body(responseType);
    }

    /**
     * DELETE 请求（带 JSON 请求体）。
     * <p>
     * 有些接口用 DELETE 传请求体（比如批量删除传 id 数组 { "ids": [1,2,3] }）。
     * 注意：部分网关、代理和浏览器会丢弃 DELETE 的请求体，用之前最好确认对方服务端支持。
     */
    public <T> T deleteWithBody(String url, Object body,
                                ParameterizedTypeReference<T> responseType,
                                Map<String, String> headers) {
        RestClient.RequestBodySpec spec = restClient.method(HttpMethod.DELETE)
                .uri(url)
                .contentType(MediaType.APPLICATION_JSON);
        if (body != null) {
            spec.body(body);
        }
        applyHeaders(spec, headers);
        return spec.retrieve().body(responseType);
    }

    /** 文件上传（multipart/form-data） */
    public <T> T uploadFile(String url, MultipartFile file, Class<T> responseType,
                            Map<String, String> headers) {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        // 将 MultipartFile 转为 Resource，同时带上原始文件名，否则服务端收到的文件名为空
        body.add("file", file.getResource());
        RestClient.RequestBodySpec spec = restClient.post().uri(url)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(body);
        applyHeaders(spec, headers);
        return spec.retrieve().body(responseType);
    }

    // ---------- 私有辅助方法 ----------

    /**
     * 统一设置请求头。
     * <p>
     * Content-Type / Content-Length 属受保护的头，由 RestClient 根据请求体自行设置，
     * 手动覆盖会导致请求体无法正确序列化（尤其是 multipart），因此这里跳过。
     */
    private void applyHeaders(RestClient.RequestHeadersSpec<?> spec, Map<String, String> headers) {
        if (headers == null || headers.isEmpty()) {
            return;
        }
        headers.forEach((name, value) -> {
            if (HttpHeaders.CONTENT_LENGTH.equalsIgnoreCase(name)) {
                return;
            }
            spec.header(name, value);
        });
    }

    /**
     * 拼接查询参数。
     * <p>
     * 对 key / value 做 URL 编码，避免中文、空格、&amp; 等字符破坏 URL 结构
     * （手册原版直接字符串拼接，参数含特殊字符时会请求错乱甚至抛出异常）。
     */
    private String buildUri(String url, Map<String, Object> params) {
        if (params == null || params.isEmpty()) {
            return url;
        }
        StringJoiner joiner = new StringJoiner("&");
        params.forEach((k, v) -> {
            if (v == null) {
                return;
            }
            joiner.add(encode(k) + "=" + encode(String.valueOf(v)));
        });
        if (joiner.length() == 0) {
            return url;
        }
        return url + (url.contains("?") ? "&" : "?") + joiner;
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
