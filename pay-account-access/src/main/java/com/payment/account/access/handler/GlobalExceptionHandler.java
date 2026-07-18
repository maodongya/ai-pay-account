package com.payment.account.access.handler; // 全局异常处理器所在包

import com.payment.account.common.exception.BizException; // 业务异常类
import com.payment.account.common.model.ApiResponse; // 统一 API 响应包装
import org.springframework.web.bind.annotation.ExceptionHandler; // 异常处理方法注解
import org.springframework.web.bind.annotation.RestControllerAdvice; // 全局控制器增强注解

/**
 * 全局异常处理。
 */
@RestControllerAdvice // 全局捕获控制器层异常
public class GlobalExceptionHandler { // 统一异常响应处理器

    @ExceptionHandler(BizException.class) // 处理业务异常
    public ApiResponse<Void> handleBizException(BizException ex) { // 将业务异常转为 API 失败响应
        return ApiResponse.fail(ex.getErrorCode().getCode(), ex.getMessage()); // 返回错误码与消息
    }

    @ExceptionHandler(IllegalArgumentException.class) // 处理非法参数异常
    public ApiResponse<Void> handleIllegalArgument(IllegalArgumentException ex) { // 将参数异常转为 API 失败响应
        return ApiResponse.fail(11004, ex.getMessage()); // 返回固定参数错误码
    }
}
