package com.fast.system.configure;

import com.fast.system.model.AjaxResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * JWT 未认证（认证失败）统一响应入口
 * <p>
 * 作用：
 * 当请求访问受保护的接口、但用户无法通过认证时（未携带 JWT、令牌已过期、
 * 令牌签名非法、令牌格式错误等），Spring Security 不会把请求继续交给业务代码，
 * 而是回调 AuthenticationEntryPoint 的 commence 方法，由我们自行决定认证失败该怎么响应。
 * <p>
 * 为什么需要它：
 * Spring Security 的默认行为是返回 302 重定向到登录页，那是为浏览器页面设计的。
 * 本项目是前后端分离的 REST 接口，前端期望始终拿到 JSON 结构。
 * 所以这里统一返回 HTTP 401 + AjaxResult 结构的 JSON 报文，
 * 前端只需判断响应体中的 code 是否为 401，即可统一弹出“登录已过期”提示并跳转登录页。
 * <p>
 * 调用链路：
 * 请求进入过滤器链
 * -> JWT 认证过滤器解析并校验令牌
 * -> 校验失败抛出 AuthenticationException
 * -> ExceptionTranslationFilter 捕获异常并调用本类的 commence 方法
 *
 * @author fast
 * @since 1.0
 */
@Component
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    /**
     * JSON 序列化工具，由 Spring Boot 自动配置并注入
     * <p>
     * 用途：把 AjaxResult 对象转换成 JSON 字符串写入响应体
     */
    @Resource
    private ObjectMapper objectMapper;

    /**
     * 认证失败时的统一响应处理方法
     * <p>
     * 该方法由 Spring Security 在认证失败时自动回调，业务代码无需显式调用。
     *
     * @param request       当前请求对象，可用于获取请求路径等上下文信息
     * @param response      当前响应对象，用于写入状态码、响应头和响应体
     * @param authException 触发本次认证失败的异常对象（如令牌过期、签名非法等）
     * @throws IOException      写入响应输出流失败时抛出
     * @throws ServletException Servlet 层处理异常时抛出
     */
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException authException) throws IOException, ServletException {
        // 1.设置 HTTP 状态码为 401 Unauthorized，语义上表示“未认证 / 身份无效”
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        // 2.声明响应体为 JSON 格式，并指定字符编码为 UTF-8，避免中文提示信息乱码
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        // 3.使用统一响应结构封装错误信息（业务状态码 401 + 中文提示），再序列化为 JSON 字符串
        //    AjaxResult 继承自 HashMap，序列化后即为扁平的 {"code":401,"msg":"..."} 结构
        String jsonResponse = objectMapper.writeValueAsString(AjaxResult.error(401, "登录已过期，请重新登录"));

        // 4.将 JSON 报文写入响应输出流，结束本次响应
        response.getWriter().println(jsonResponse);
    }
}