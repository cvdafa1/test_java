package org.example.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.example.response.Result;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;
import java.util.stream.Collectors;


@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 业务异常：可预期的错误，返回具体业务信息
     * 日志级别用 warn，因为是预期内的，不需要 error 告警
     */
    @ExceptionHandler(BusinessException.class)
    public Result<?> handleBusinessException(BusinessException e, HttpServletRequest request) {
        log.warn("业务异常 | uri={} | code={} | msg={}",
                request.getRequestURI(), e.getCode(), e.getMessage());
        return Result.error(e.getCode(), e.getMessage());
    }

    /**
     * @RequestBody + @Valid 校验失败
     * 提取每个字段的具体错误信息，返回结构化结果
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<?> handleValidationException(MethodArgumentNotValidException e) {
        // 提取所有字段错误
        List<Result.FieldError> errors = e.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(fe -> new Result.FieldError(fe.getField(), fe.getDefaultMessage()))
                .collect(Collectors.toList());

        log.warn("参数校验失败 | errors={}", errors);
        return Result.validationError(errors);
    }

    /**
     * 参数类型不匹配（如路径参数 /users/abc 期望 Long 却传了 String）
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<?> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        String message = String.format("参数[%s]类型不匹配，期望类型：%s",
                e.getName(), e.getRequiredType() != null ? e.getRequiredType().getSimpleName() : "未知");
        log.warn("参数类型不匹配 | {}", message);
        return Result.error(400, message);
    }

    /**
     * IllegalArgumentException：业务代码中主动抛出的参数错误
     * 这类异常信息通常是开发者写的，可以安全返回
     */
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<?> handleIllegalArgument(IllegalArgumentException e) {
        log.warn("非法参数 | msg={}", e.getMessage());
        return Result.error(400, e.getMessage());
    }

    /**
     * 兜底：所有未预期的异常
     * ① 用 error 级别记录完整堆栈，方便排查
     * ② 只返回固定文案，不暴露任何内部信息
     */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Result<?> handleException(Exception e, HttpServletRequest request) {
        // 完整堆栈写入日志，e 作为最后一个参数，SLF4J 会自动打印堆栈
        log.error("未预期异常 | method={} | uri={} | type={}",
                request.getMethod(), request.getRequestURI(), e.getClass().getName(), e);

        // 返回给前端的只有固定文案，绝不暴露 e.getMessage()
        return Result.error(500, "服务器内部错误，请稍后重试");
    }
}