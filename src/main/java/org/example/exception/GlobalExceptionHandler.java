package org.example.exception;

import org.example.response.Result;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public Result<?> handleBusinessException(BusinessException e) {
        return Result.error(e.getCode(), e.getMessage());
    }

    /** 参数校验 / 类型不匹配等 */
    @ExceptionHandler({IllegalArgumentException.class, MethodArgumentNotValidException.class})
    public Result<?> handleBadRequest(Exception e) {
        return Result.error(400, e.getMessage());
    }

    /** 兜底：任何未预期异常都返回 Result，不再裸 500 */
    @ExceptionHandler(Exception.class)
    public Result<?> handleException(Exception e) {
        // 建议这里打日志：log.error("unexpected error", e);
        return Result.error(500, "服务器内部错误：" + e.getMessage());
    }
}
