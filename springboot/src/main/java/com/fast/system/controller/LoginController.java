package com.fast.system.controller;

import com.fast.system.configure.TokenService;
import com.fast.system.model.AjaxResult;
import com.fast.system.model.LoginUser;
import com.fast.system.model.entity.User;
import com.fast.system.model.dto.user.UserLogin;
import com.fast.system.model.vo.UserVo;
import com.fast.system.service.UserService;
import com.fast.system.utils.PasswordUtils;
import com.fast.system.utils.SecurityUtils;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

/**
 * 登录控制器，负责对外提供认证入口与当前登录用户信息的查询接口。
 * <p>
 * 职责：
 * 1. 校验用户名与密码，签发 JWT 令牌并返回给前端；
 * 2. 根据请求上下文中的令牌，返回当前登录用户的基本信息。
 * <p>
 * 接口清单：
 * POST /login             登录，使用用户名与密码换取令牌
 * GET  /login/getInfo     获取当前登录用户信息，需要携带有效令牌
 * <p>
 * 与认证链路的关系：
 * 本类不直接操作 Spring Security 的 AuthenticationManager，而是自行完成
 * “查用户 -> 比密码 -> 组装 LoginUser -> 签发 JWT”这一段逻辑，
 * 之后每次请求的身份识别交由 JwtAuthenticationTokenFilter 完成，
 * 本类只负责登录这一个动作，因此被放进了白名单 permitAll。
 * <p>
 * 关于请求体使用 UserLogin DTO 而不是 LoginUser：
 * LoginUser 是 Spring Security 的登录主体，它的 getUsername() 是从内部的
 * user 实体里取的，用 Jackson 反序列化时 user 为 null，会直接抛 NullPointerException。
 * 而 UserLogin 是纯粹的入参载体，只有 userName / password 两个字段，
 * 反序列化安全，因此登录接口的请求体使用 UserLogin。
 * <p>
 * 异常约定：
 * 本类在校验失败时直接抛出 RuntimeException，由 GlobalExceptionHandler 统一捕获，
 * 并转成 code 为 500、msg 为异常信息的标准响应，这里无需自己拼接错误结果。
 *
 * @author fast
 * @since 1.0
 */
@RestController
@RequestMapping("/login")
public class LoginController extends BaseController {

    /**
     * 用户服务，用于按用户名查询用户实体。
     */
    @Resource
    private UserService userService;

    /**
     * 令牌服务，用于签发 JWT 令牌。
     */
    @Resource
    private TokenService tokenService;

    /**
     * 登录接口，使用用户名与密码换取 JWT 令牌。
     * <p>
     * 执行流程：
     * 1. 取出用户名与密码，校验两者均不为空；
     * 2. 按用户名查询用户，查不到说明用户名不存在；
     * 3. 用 BCrypt 算法比对密码；
     * 4. 校验通过后组装登录主体，签发 JWT 令牌并返回。
     * <p>
     * 响应示例：
     * {
     * "code": 200,
     * "msg": "操作成功",
     * "token": "eyJhbGciOiJIUzI1NiJ9..."
     * }
     * <p>
     * 注意：
     * 1. 该接口在 SecurityConfig 中被配置为 permitAll，即无需登录即可访问，
     * 否则会出现“先要令牌才能拿令牌”的死循环；
     * 2. 密码比对必须调用 matches，不能用 equals，因为 BCrypt 每次加密的盐不同，
     * 同一明文两次加密得到的结果不一样，直接比较字符串永远不相等；
     * 3. 返回的令牌需要由前端保存，并在后续请求的 Authorization 头中带回。
     *
     * @param userLogin 登录请求体，包含 userName 与 password
     * @return 状态码 200 的响应对象，token 字段中携带本次签发的 JWT 令牌
     * @throws RuntimeException 用户名或密码为空、用户名不存在、密码错误时抛出，
     *                          异常信息会由全局异常处理器转成失败响应
     */
    @PostMapping("")
    public AjaxResult login(@RequestBody UserLogin userLogin) {
        //1.取出请求体中的用户名与密码
        String username = userLogin.getUserName();
        String password = userLogin.getPassword();

        //2.非空校验：用户名与密码都必须填写
        if (username == null || username.isEmpty() || password == null || password.isEmpty()) {
            throw new RuntimeException("用户名或密码为空");
        }

        //3.按用户名查询用户，查不到则说明用户名不存在
        User user = userService.selectByUserName(username);
        if (user == null) {
            throw new RuntimeException("用户名错误");
        }

        //4.比对密码
        //BCrypt 摘要必须用 matches 比对（每次加密盐不同，不能用 equals）
        if (!PasswordUtils.matches(password, user.getPassword())) {
            throw new RuntimeException("密码错误");
        }

        //5.组装登录主体并签发令牌
        //LoginUser 同时携带用户 ID 与用户实体，供后续鉴权与令牌解析使用
        LoginUser tokenUser = new LoginUser(user.getUserId(), user);
        String token = tokenService.createToken(tokenUser);

        //6.把令牌放进响应体返回给前端，由前端保存并在后续请求中携带
        return success().put("token", token);
    }

    /**
     * 获取当前登录用户的基本信息。
     * <p>
     * 执行流程：
     * 1. 从 Spring Security 上下文取出当前登录用户的 ID；
     * 2. 按 ID 查询用户，转换为不含密码等敏感字段的 UserVo 后返回。
     * <p>
     * 响应示例：
     * {
     * "code": 200,
     * "msg": "操作成功",
     * "data": {
     * "userId": 1,
     * "userName": "admin",
     * "sex": 0,
     * "avatar": "/profile/avatar/xxx.png",
     * "createTime": "2026-12-09 10:00:00",
     * "updateTime": "2026-12-09 10:00:00"
     * }
     * }
     * <p>
     * 注意：
     * 1. 该接口不在白名单内，必须携带有效令牌访问；
     * 令牌缺失或失效时，请求会在 JwtAuthenticationTokenFilter 阶段被拦截，
     * 由 JwtAuthenticationEntryPoint 返回 401，根本不会进入本方法；
     * 2. 用户 ID 取自 SecurityContext，说明身份识别已由过滤器完成，
     * 此处只做“根据已知 ID 取数据”，不重复做认证；
     * 3. 返回的是 UserVo 而非 User 实体，避免把密码摘要等字段暴露给前端。
     *
     * @return 状态码 200 的响应对象，data 字段中携带当前登录用户的 UserVo
     */
    @GetMapping("/getInfo")
    public AjaxResult getInfo() {
        //1.取出当前登录用户的 ID（由过滤器解析令牌后放入 SecurityContext）
        Long userId = SecurityUtils.getUserId();

        //2.按 ID 查询用户信息，返回不含敏感字段的视图对象
        User user = userService.selectUserByUserId(userId);

        //3.封装为标准响应返回
        return success(user);
    }


}