package com.fast.system.exception;

import com.fast.system.model.AjaxResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 全局异常处理器。
 *
 * 通过 @RestControllerAdvice 声明为全局 Advice，配合 @ExceptionHandler 拦截 Controller 层
 * 抛出的各类异常，统一转换成 AjaxResult 响应结构返回给前端，避免异常堆栈直接暴露到接口响应中。
 *
 * 匹配规则说明：
 *   1. Spring 会按照异常处理器方法声明的异常类型，从最精确的类型开始匹配，
 *      因此 NoResourceFoundException 会被 handleNotFound 捕获，而不会落到 handleException。
 *   2. 同一个异常类型存在多个处理方法时，可能抛出 AmbiguousException，需保证匹配唯一。
 *
 * @author fast
 * @since 1.0
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理运行时异常。
     *
     * 覆盖 NullPointerException、BusinessException 等 RuntimeException 子类，
     * 打印完整异常堆栈便于排查，并将异常信息作为失败提示返回前端。
     *
     * @param e 捕获到的运行时异常
     * @return 状态码 500 的失败响应
     */
    @ExceptionHandler(RuntimeException.class)
    public AjaxResult handleRuntimeException(RuntimeException e) {
        log.error("RuntimeException", e);
        return AjaxResult.error(e.getMessage());
    }

    /**
     * 处理非运行时异常及其他未捕获异常。
     *
     * 作为兜底处理方法，拦截 IOException 等受检异常以及未被上面方法匹配到的异常，
     * 保证接口始终返回统一结构的 JSON，而不是 Spring 默认的 /error 页面。
     *
     * @param e 捕获到的异常
     * @return 状态码 500 的失败响应
     */
    @ExceptionHandler(Exception.class)
    public AjaxResult handleException(Exception e) {
        log.error("Exception", e);
        return AjaxResult.error(e.getMessage());
    }

    /**
     * 处理静态资源或接口路径不存在的情况。
     *
     * Spring Boot 3 中请求路径未匹配到任何 Controller 时会抛出该异常，
     * 这里统一返回 404 业务码与"接口不存在"提示，不再输出冗长的异常信息。
     *
     * @param e 捕获到的资源未找到异常
     * @return 状态码 404 的失败响应
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public AjaxResult handleNotFound(NoResourceFoundException e) {
        return AjaxResult.error(404, "接口不存在");
    }
}