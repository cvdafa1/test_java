package org.example.service;

import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.utils.RestClientUtil;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 调用外部接口的示例：使用「建类 + ParameterizedTypeReference」的方式收发数据
 * <p>
 * 把 JSON 的每一层都映射成 Java 类：
 * <pre>
 * {                          → ApiResponse&lt;PageData&lt;RemoteUser&gt;&gt;
 *   "code": 200,             →   code        （成功失败看它）
 *   "message": "ok",         →   message     （失败原因）
 *   "data": {                →   data : PageData
 *     "totalElements": 25,   →     totalElements
 *     "content": [           →     content : List&lt;RemoteUser&gt;
 *       { "userNo": ... }    →       RemoteUser
 *     ]
 *   },
 *   "timestamp": ...         →   timestamp
 * }
 * </pre>
 * 优点：有编译期检查，字段名写错立刻报错；缺点：每层对象都要建一个类。
 * <p>
 * 所有请求类和响应类都以静态内部类形式写在同一个文件里，不复用项目已有的 DTO/VO。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RestClientCallService {

    /** 分页查询接口 */
    private static final String URL_PAGE = "/sys/user";
    /** 新增接口（POST） */
    private static final String URL_ADD = "/sys/user";
    /** 更新接口（PUT） */
    private static final String URL_UPDATE = "/sys/user";
    /** 删除接口（DELETE） */
    private static final String URL_DELETE = "/sys/user";

    private final RestClientUtil restClientUtil;

    // ==================== 查询 ====================

    /**
     * 分页查询用户。
     *
     * @param page 页码，从 0 开始
     * @param size 每页条数
     * @return 外层统一响应；请求异常时 code 为 500
     */
    public ApiResponse<PageData<RemoteUser>> fetchUserPage(int page, int size) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("page", page);
        params.put("size", size);

        try {
            // 关键点：用 ParameterizedTypeReference 把完整泛型信息传给 RestClient，
            // 这样 content 里的元素才会变成 RemoteUser，而不是 LinkedHashMap。
            return restClientUtil.get(
                    URL_PAGE,
                    new ParameterizedTypeReference<ApiResponse<PageData<RemoteUser>>>() {},
                    buildHeaders(),
                    params);
        } catch (Exception e) {
            log.error("分页查询失败: {}", URL_PAGE, e);
            return error(500, "查询失败: " + e.getMessage());
        }
    }

    // ==================== 新增 ====================

    /**
     * 新增用户。
     * <p>
     * 请求体：{ "userNo": "...", "username": "...", "password": "...", ... }
     * 响应体：{ "code": 200, "data": { 新建的用户 }, "message": "新增成功" }
     *
     * @param req 新增请求体
     * @return 外层统一响应，data 为新建的用户
     */
    public ApiResponse<RemoteUser> addUser(UserAddRequest req) {
        try {
            return restClientUtil.post(
                    URL_ADD,
                    req,
                    new ParameterizedTypeReference<ApiResponse<RemoteUser>>() {},
                    buildHeaders());
        } catch (Exception e) {
            log.error("新增用户失败", e);
            return error(500, "新增失败: " + e.getMessage());
        }
    }

    // ==================== 更新 ====================

    /**
     * 更新用户。
     * <p>
     * 请求体：{ "id": 1, "nickname": "...", ... }，password 不传表示不修改密码
     * 响应体：{ "code": 200, "data": { 更新后的用户 }, "message": "更新成功" }
     *
     * @param req 更新请求体
     * @return 外层统一响应，data 为更新后的用户
     */
    public ApiResponse<RemoteUser> updateUser(UserUpdateRequest req) {
        try {
            return restClientUtil.put(
                    URL_UPDATE,
                    req,
                    new ParameterizedTypeReference<ApiResponse<RemoteUser>>() {},
                    buildHeaders());
        } catch (Exception e) {
            log.error("更新用户失败", e);
            return error(500, "更新失败: " + e.getMessage());
        }
    }

    // ==================== 删除 ====================

    /**
     * 批量删除用户。
     * <p>
     * 注意：这个接口用 DELETE + 请求体传 id 数组，比较特殊。
     * 请求体：[1, 2, 3]
     * 响应体：{ "code": 200, "data": null, "message": "删除成功" }，data 为 null
     *
     * @param ids 要删除的用户 id 列表
     * @return 外层统一响应，data 恒为 null
     */
    public ApiResponse<Void> deleteUsers(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return error(400, "id 列表不能为空");
        }
        try {
            return restClientUtil.deleteWithBody(
                    URL_DELETE,
                    ids,
                    new ParameterizedTypeReference<ApiResponse<Void>>() {},
                    buildHeaders());
        } catch (Exception e) {
            log.error("删除用户失败", e);
            return error(500, "删除失败: " + e.getMessage());
        }
    }

    // ==================== 辅助方法 ====================

    /** 统一请求头；token 由调用方传入或从上下文获取 */
    private Map<String, String> buildHeaders() {
        Map<String, String> headers = new LinkedHashMap<>();
        String token = currentToken();
        if (token != null && !token.isBlank()) {
            headers.put("Authorization", "Bearer " + token);
        }
        return headers;
    }

    /** 构造一个失败响应，避免调用方拿到 null */
    private <T> ApiResponse<T> error(int code, String message) {
        ApiResponse<T> resp = new ApiResponse<>();
        resp.setCode(code);
        resp.setMessage(message);
        return resp;
    }

    /** 从当前请求上下文拿 token，这里用占位实现 */
    private String currentToken() {
        return "";
    }

    // ==================== 请求类（不复用项目现有 DTO） ====================

    /**
     * 新增用户请求体。
     * <p>
     * 字段名对应服务端 UserCreateDTO，但这里是独立定义的类，不依赖项目内部 DTO。
     */
    @Data
    public static class UserAddRequest {
        private String userNo;
        private String username;
        /** 明文密码，服务端会 BCrypt 加密后入库 */
        private String password;
        private String nickname;
        private String email;
        private String phone;
        /** 0 禁用 / 1 正常，不传默认 1 */
        private Integer status;
    }

    /**
     * 更新用户请求体。
     * <p>
     * 不含 username（服务端不允许改登录名）；password 为 null 表示不修改。
     */
    @Data
    public static class UserUpdateRequest {
        /** 必填，用户主键 */
        private Long id;
        private String userNo;
        /** 为 null 或空字符串表示不修改密码 */
        private String password;
        private String nickname;
        private String email;
        private String phone;
        private Integer status;
    }

    // ==================== 响应类 ====================

    /**
     * 外层统一响应：{ "code": 200, "message": "ok", "data": {...}, "timestamp": 123 }
     * <p>
     * 你只关心成功失败和 content 时，也可以用 {@code ApiResponse<PageData<RemoteUser>>}，
     * 其余字段 Jackson 会自动忽略。
     */
    @Data
    public static class ApiResponse<T> {
        /** 业务状态码：200 成功 */
        private int code;
        private String message;
        /** 真正的业务数据，类型由调用方指定 */
        private T data;
        /** 服务端时间戳，不需要可以删掉 */
        private long timestamp;
    }

    /**
     * 分页结果：{ "content": [...], "totalElements": 25, "totalPages": 3, ... }
     * <p>
     * 只声明会用到的字段，JSON 里多出来的字段（pageable、sort、first 等）会被自动忽略，
     * 不影响反序列化。如果只要 content，把其余几个删掉也可以。
     */
    @Data
    public static class PageData<T> {
        /** 当前页数据 */
        private List<T> content;
        /** 总条数，可能很大，必须用 long */
        private long totalElements;
        /** 总页数 */
        private int totalPages;
        /** 当前页码，从 0 开始 */
        private int number;
        /** 每页条数 */
        private int size;
    }

    /**
     * 用户对象：对应 content 数组里的每一个元素。
     * <p>
     * 字段名必须和 JSON 的 key 一致，否则反序列化后是 null。
     */
    @Data
    public static class RemoteUser {
        private String userNo;
        private String username;
        private String nickname;
        private String email;
        private String phone;
        /** 0 禁用 / 1 正常 */
        private Integer status;
        /**
         * 创建时间。
         * 服务端返回的格式不统一（有的带微秒、有的不带），LocalDateTime 都能解析；
         * 若换成 Date/Instant，没有时区标识的字符串会报错，所以这里用 LocalDateTime 最稳妥。
         */
        private LocalDateTime createTime;
    }
}
