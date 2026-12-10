package org.example.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.service.RestClientCallService;
import org.example.service.RestClientCallService.ApiResponse;
import org.example.service.RestClientCallService.PageData;
import org.example.service.RestClientCallService.RemoteUser;
import org.example.service.RestClientCallService.UserAddRequest;
import org.example.service.RestClientCallService.UserUpdateRequest;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * RestClient 调用示例：查 / 增 / 改 / 删
 * <p>
 * 这里的接口本身只是「触发器」，真正干活的是 {@link RestClientCallService}，
 * 它用 RestClient 去请求目标服务的同名接口，并用建类的方式解析响应。
 */
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/http")
@Tag(name = "调用三方服务", description = "演示用 RestClient 调用外部接口并解析响应")
public class HttpController {

    private final RestClientCallService restClientCallService;

    @GetMapping
    @Operation(summary = "查询用户分页", description = "GET /sys/user，解析 ApiResponse<PageData<RemoteUser>>")
    public ApiResponse<PageData<RemoteUser>> getUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return restClientCallService.fetchUserPage(page, size);
    }

    @PostMapping
    @Operation(summary = "新增用户", description = "POST /sys/user，请求体为 UserAddRequest，响应解析为 ApiResponse<RemoteUser>")
    public ApiResponse<RemoteUser> addUser(@RequestBody UserAddRequest req) {
        return restClientCallService.addUser(req);
    }

    @PutMapping
    @Operation(summary = "更新用户", description = "PUT /sys/user，password 不传表示不修改密码")
    public ApiResponse<RemoteUser> updateUser(@RequestBody UserUpdateRequest req) {
        return restClientCallService.updateUser(req);
    }

    @DeleteMapping
    @Operation(summary = "批量删除用户", description = "DELETE /sys/user，请求体为 id 数组")
    public ApiResponse<Void> deleteUsers(
            @Parameter(description = "要删除的用户 id 列表") @RequestBody List<Long> ids) {
        return restClientCallService.deleteUsers(ids);
    }
}
