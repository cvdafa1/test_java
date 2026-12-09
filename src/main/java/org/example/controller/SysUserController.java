package org.example.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.DTO.UserCreateDTO;
import org.example.DTO.UserPageQuery;
import org.example.DTO.UserUpdateDTO;
import org.example.VO.UserVO;
import org.example.response.Result;
import org.example.service.SysUserService;
import org.springframework.data.domain.Page;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/sys")
@Tag(name = "用户管理", description = "新增/更新/删除/查询")
public class SysUserController {
    private final SysUserService sysUserService;


    @GetMapping(value = "/user")
    @Operation(summary = "查询用户列表", description = "")
    public Result<Page<UserVO>> getUserList(@Validated UserPageQuery query) {
        Page<UserVO> result =  sysUserService.getUserList(query);
        return Result.success(result);

    }

    @PostMapping(value = "/user")
    @Operation(summary = "新增用户", description = "")
    public Result<UserVO> createUser(@RequestBody @Valid UserCreateDTO dto) {
        UserVO result = sysUserService.saveUser(dto);
        return Result.success(result, "新增成功");

    }

    @PutMapping(value = "/user")
    @Operation(summary = "更新用户", description = "password 不传则不修改密码")
    public Result<UserVO> updateUser(@RequestBody @Valid UserUpdateDTO dto) {
        UserVO result = sysUserService.updateUser(dto);
        return Result.success(result, "更新成功");

    }

    @DeleteMapping(value = "/user")
    @Operation(summary = "删除用户", description = "")
    public Result<Void> delUser(@RequestBody List<Long> userlist) {
        sysUserService.deleteUser(userlist);
        return Result.success("删除成功");

    }
}