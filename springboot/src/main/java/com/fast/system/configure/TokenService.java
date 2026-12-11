package com.fast.system.configure;

import com.fast.system.model.LoginUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import lombok.extern.slf4j.Slf4j;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;
import java.util.HashMap;
import java.util.concurrent.TimeUnit;

/**
 * JWT 令牌服务
 * <p>
 * 职责：
 * 承担令牌的“签发”与“解析”两个环节。
 * 签发：登录成功后，把用户信息封装成一个不可篡改的字符串（JWT）交给前端保存；
 * 此后客户端每次请求都带上这个字符串，服务端只需验签即可还原出用户身份，
 * 无需再查询数据库。
 * 解析：从请求头中取出令牌，校验签名与有效期，再把载荷还原成登录用户对象。
 * <p>
 * 令牌结构（形如 xxx.yyy.zzz）：
 * 1. Header     —— 令牌类型与签名算法说明
 * 2. Payload    —— 业务载荷，本类中存放的是序列化后的 LoginUser
 * 3. Signature  —— 使用服务端密钥对前两部分计算的 HMAC 签名，用于防篡改
 * <p>
 * 形象比喻：
 * 可以把这个类看做是系统的“发号台 + 检票台”，只有它掌握唯一的密钥（token.secret），
 * 因此只有它能签发出可信的令牌；而任何拿到令牌的人都能通过验签确认令牌未被篡改。
 * <p>
 * 安全提示：
 * JWT 的 Payload 部分只是 Base64 编码，并非加密，任何拿到令牌的人都可以直接解出内容。
 * 因此本类把整个 LoginUser（包含密码）放入载荷的做法存在信息暴露风险，
 * 仅适合内部网络或演示项目使用；生产环境应改为只放入用户 ID 等最小必要信息，
 * 或对载荷做加密。
 *
 * @author fast
 * @since 1.0
 */
@Slf4j
@Component
public class TokenService {

    /**
     * 令牌所在的 HTTP 请求头名称
     * <p>
     * 取自配置文件 token.header，默认为 Authorization，
     * 约定前端以 “Authorization: Bearer ” 加上令牌文本的形式携带令牌。
     * <p>
     * 注意：本类目前仅负责签发，不负责读取。该配置项将由后续的令牌校验过滤器
     * 用来从请求头中提取令牌。
     */
    @Value("${token.header}")
    private String header;

    /**
     * 令牌签名密钥
     * <p>
     * 取自配置文件 token.secret，是签发与校验令牌唯一可信的依据：
     * 服务端用它签名，客户端无法伪造，任何密钥泄露都等同于认证体系失效。
     * <p>
     * 安全要求：该值应足够长（HMAC-SHA 算法要求至少 32 字节），
     * 且必须通过环境变量或配置中心注入，而非硬编码在代码或版本库中。
     */
    @Value("${token.secret}")
    private String secret;

    /**
     * 令牌有效期，单位：分钟
     * <p>
     * 取自配置文件 token.expireTime，默认 300 分钟（5 小时）。
     * 超过该时长后令牌即失效，用户需要重新登录。
     */
    @Value("${token.expireTime}")
    private Long expireTime;

    /**
     * 转换后的 HMAC 签名密钥对象
     * <p>
     * String 形式的密钥无法直接用于 JJWT 的签名与验签，需要先转换成 Key。
     * 该转换过程涉及摘要算法选择，因此放在 init() 中于容器启动时一次性完成，
     * 避免每次签发令牌都重复计算。
     */
    private Key secretKey;

    /**
     * JSON 序列化工具
     * <p>
     * 用于把 LoginUser 对象转换为 JSON 字符串后写入令牌载荷。
     * Spring Boot 已自动配置好该 Bean，无需手动注册。
     */
    @Resource
    private ObjectMapper objectMapper;

    /**
     * 初始化签名密钥
     * <p>
     * 由 Spring 在容器启动完成依赖注入后自动调用（@PostConstruct 生命周期回调），
     * 把配置中的密钥字符串转换为可用于 HMAC 签名的 Key 对象。
     * <p>
     * Keys.hmacShaKeyFor(byte[]) 会依据密钥字节长度自动选择合适的
     * HMAC 算法（HS256 / HS384 / HS512），密钥长度不足 32 字节时会直接抛出异常。
     */
    @PostConstruct
    public void init() {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 为指定用户签发一个 JWT 令牌
     * <p>
     * 执行流程：
     * 1. 取当前时间戳，换算出本次令牌的过期时刻
     * 2. 把登录时间与过期时间回填到 LoginUser 中
     * 3. 将用户对象序列化为 JSON，作为 user_key 声明写入载荷
     * 4. 设置过期声明并使用服务端密钥签名，最终压缩为字符串
     * <p>
     * 注意：Jwts.Builder.setClaims(Map) 会整体替换已有的声明集合，
     * 因此必须先调用 setClaims 再调用 setExpiration；
     * 若顺序颠倒，过期时间会被覆盖掉，签发出的令牌将永不过期。
     *
     * @param loginUser 待签发的登录用户对象，不能为 null
     * @return 签名并压缩后的 JWT 令牌字符串
     */
    public String createToken(LoginUser loginUser) {
        //1.记录当前时刻
        long now = System.currentTimeMillis();

        //2.计算过期时刻: 当前时间 + 配置的有效期(分钟转换为毫秒)
        long expirationTime = now + TimeUnit.MINUTES.toMillis(expireTime);

        //3.把登录时间与过期时间回填到用户对象中
        //注意: 这里会直接修改调用方传入的对象，属于"就地修改"的副作用
        loginUser.setLoginTime(now);
        loginUser.setExpireTime(expirationTime);

        //4.组装令牌载荷: 把用户对象序列化成 JSON 字符串放入 user_key 声明
        HashMap<String, Object> claims = new HashMap<>();
        try {
            claims.put("user_key", objectMapper.writeValueAsString(loginUser));
        } catch (Exception e) {
            //序列化异常意味着无法完成签发, 直接中断流程并保留原始异常便于排查
            throw new RuntimeException("序列化用户信息失败", e);
        }

        //5.构建并签名令牌
        //setClaims 必须在 setExpiration 之前调用, 否则过期时间会被覆盖
        //signWith 使用的是启动时初始化好的 HMAC 密钥, 保证只有服务端能签发
        return Jwts.builder()
                .setClaims(claims)
                .setExpiration(new Date(expirationTime))
                .signWith(secretKey)
                .compact();
    }

    /**
     * 从请求头中提取令牌并还原出登录用户
     * <p>
     * 流程：
     * 1. 从请求头取出令牌文本（去掉 “Bearer ” 前缀）
     * 2. 解析令牌，校验签名与有效期，同时取出载荷声明
     * 3. 从载荷的 user_key 声明中取出 JSON 文本，反序列化为 LoginUser 对象
     * <p>
     * 容错约定：
     * 令牌缺失、令牌被篡改、签名不匹配、令牌已过期这四种情况统一返回 null，
     * 由调用方（令牌校验过滤器）据此判定为“未认证”，并转交
     * JwtAuthenticationEntryPoint 输出 401 响应。
     *
     * @param request 当前请求对象
     * @return 解析成功返回登录用户对象；令牌缺失或解析失败时返回 null
     */
    public LoginUser getLoginUserFromHeader(HttpServletRequest request) {
        //1.从请求头提取令牌文本, 内部已处理 Bearer 前缀
        String token = getToken(request);

        //2.请求头中没有携带令牌: 视为未认证, 直接返回 null
        if (!StringUtils.hasText(token)) {
            return null;
        }

        try {
            //3.解析令牌: 内部会验签并校验有效期, 不合法时抛出 JwtException
            Claims claims = parseToken(token);

            //4.取出载荷中的 user_key 声明, 签发时写入的是 LoginUser 的 JSON 文本
            String userKey = claims.get("user_key", String.class);
            if (!StringUtils.hasText(userKey)) {
                return null;
            }

            //5.反序列化还原为登录用户对象, 供 Spring Security 放入 SecurityContext
            return objectMapper.readValue(userKey, LoginUser.class);
        } catch (Exception e) {
            //令牌被篡改、签名不匹配或已过期时在此兜底, 记录日志并返回 null 表示认证失败
            log.error("解析令牌失败: {}", e.getMessage(), e);
        }
        return null;
    }

    /**
     * 从请求头中提取令牌文本
     * <p>
     * 若令牌以 “Bearer ” 开头，则去掉该前缀只保留令牌本身；
     * 否则原样返回（兼容前端直接把令牌放进请求头的场景）。
     *
     * @param request 当前请求对象
     * @return 令牌字符串，取不到时返回 null
     */
    private String getToken(HttpServletRequest request) {
        String token = request.getHeader(header);

        if (StringUtils.hasText(token) && token.startsWith("Bearer ")) {
            return token.substring(7);
        }

        return token;
    }

    /**
     * 解析令牌并取出载荷声明
     * <p>
     * 使用启动时初始化好的 HMAC 密钥验签，签名不合法或令牌已过期时
     * 会抛出 JwtException 系列的异常，由调用方统一捕获。
     *
     * @param token 待解析的 JWT 令牌字符串
     * @return 令牌中的载荷声明集合
     */
    private Claims parseToken(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(secretKey)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    /**
     * 校验令牌是否已过期
     *
     * 用途：
     *   从登录用户对象中取出本次令牌的过期时间戳，与当前服务器时间比较，
     *   若已过期则抛出异常中断处理。用于那些已经解析出登录用户、
     *   但仍需二次确认令牌有效性的业务场景。
     *
     * 判断逻辑：
     *   剩余可用时间 = 过期时间戳 - 当前时间戳
     *   该差值小于等于 0，说明令牌已到期或恰好到期，视为过期。
     *
     * 注意：
     *   1. 本方法只校验“时间”这一个维度。JWT 本身在解析阶段（parseToken）
     *      已经完成了签名与有效期的校验，这里属于业务层的重复确认。
     *   2. expireTime 为 null 时，下面的拆箱操作会抛出 NullPointerException。
     *      该字段由 createToken 在签发时回填，正常流程下不会为 null；
     *      但若登录用户对象是外部构造的，需自行保证其已被正确赋值。
     *
     * @param loginUser 待校验的登录用户对象，不能为 null，且其中的过期时间戳需已回填
     * @throws RuntimeException 令牌已过期时抛出，异常信息为“令牌已过期”
     */
    public void verifyToken(LoginUser loginUser) {
        //1.取出本次令牌的过期时间戳(毫秒), 由 createToken 签发时回填
        Long expireTime = loginUser.getExpireTime();

        //2.取当前服务器时间戳(毫秒)
        long currentTime = System.currentTimeMillis();

        //3.比较剩余可用时间: 小于等于 0 表示已过期, 直接抛异常中断
        if (expireTime - currentTime <= 0) {
            throw new RuntimeException("令牌已过期");
        }

    }
}