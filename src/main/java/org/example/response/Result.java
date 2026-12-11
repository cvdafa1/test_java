package org.example.response;


import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 通用响应对象
 * 统一API返回格式
 *
 * @author cmdAdmin
 * @since 1.0.0
 */
@Data
public class Result<T> implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 状态码
     * 200-成功，500-失败
     */
    private int code;

    /**
     * 返回消息
     */
    private String message;

    /**
     * 返回数据
     */
    private T data;

    /**
     * 时间戳
     */
    private long timestamp;

    private List<FieldError> errors; // 校验错误列表（失败时返回）

    /**
     * 构造方法
     */
    public Result() {
        this.timestamp = System.currentTimeMillis();
    }

    /**
     * 成功返回结果
     *
     * @param data 返回数据
     * @param <T> 数据类型
     * @return 响应对象
     */
    public static <T> Result<T> success(T data) {
        Result<T> result = new Result<>();
        result.setCode(200);
        result.setMessage("操作成功");
        result.setData(data);
        return result;
    }

    /**
     * 成功返回结果
     *
     * @param <T> 数据类型
     * @return 响应对象
     */
    public static <T> Result<T> success(String message) {
        Result<T> result = new Result<>();
        result.setCode(200);
        result.setMessage(message);
        return result;
    }

    /**
     * 成功返回结果
     *
     * @param data 返回数据
     * @param message 返回消息
     * @param <T> 数据类型
     * @return 响应对象
     */
    public static <T> Result<T> success(T data, String message) {
        Result<T> result = new Result<>();
        result.setCode(200);
        result.setMessage(message);
        result.setData(data);
        return result;
    }

    /**
     * 失败返回结果
     *
     * @param message 返回消息
     * @param <T> 数据类型
     * @return 响应对象
     */
    public static <T> Result<T> error(String message) {
        Result<T> result = new Result<>();
        result.setCode(500);
        result.setMessage(message);
        return result;
    }

    /**
     * 失败返回结果
     *
     * @param code 状态码
     * @param message 返回消息
     * @param <T> 数据类型
     * @return 响应对象
     */
    public static <T> Result<T> error(int code, String message) {
        Result<T> result = new Result<>();
        result.setCode(code);
        result.setMessage(message);
        return result;
    }

    /**
     * 失败返回结果
     *
     * @param code 状态码
     * @param message 返回消息
     * @param data 返回数据
     * @param <T> 数据类型
     * @return 响应对象
     */
    public static <T> Result<T> error(int code, String message, T data) {
        Result<T> result = new Result<>();
        result.setCode(code);
        result.setMessage(message);
        result.setData(data);
        return result;
    }



    // 校验错误
    public static <T> Result<T> validationError(List<FieldError> errors) {
        Result<T> response = new Result<>();
        response.setCode(400);
        response.setMessage("参数校验失败");
        response.setErrors(errors);
        return response;
    }

    // 内部类：字段级错误详情
    @Data
    public static class FieldError {
        private String field;   // 字段名
        private String message; // 错误信息

        public FieldError(String field, String message) {
            this.field = field;
            this.message = message;
        }
    }
}
