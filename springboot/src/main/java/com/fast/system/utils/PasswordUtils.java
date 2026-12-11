package com.fast.system.utils;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * 密码加密与校验工具类
 *
 * <p>统一封装密码的"加密存储"和"登录校验"两件事，业务代码里不要再自己
 * 拼接盐值、调用 MD5，也不要用 {@code equals} 直接比较数据库中的密码。</p>
 *
 * <p>采用的算法是 <b>BCrypt</b>（Spring Security 自带的实现）：</p>
 * <ul>
 *     <li>每次 {@link #encryptPassword(String)} 都会随机生成盐，
 *         同一个明文两次加密得到的结果不同，因此加密结果<b>不能</b>再用 equals 比较；</li>
 *     <li>校验必须调用 {@link #matches(String, String)}，由算法内部取出盐再计算比对；</li>
 *     <li>加密后是 60 个字符的字符串，形如 {@code $2a$10$N9qo8uLOickgx2ZMRZoMye...}，
 *         数据库 password 字段长度至少要 60（当前是 varchar(255)，够用）。</li>
 * </ul>
 *
 * <p>为什么不用 MD5 / SHA256：这类通用摘要算法速度快、可被彩虹表批量破解，
 * 且不加盐时相同密码的摘要完全一样。BCrypt 专门为密码设计，内置盐值，
 * 并带有可调的计算强度（默认 10 轮，耗时约几十毫秒），显著提高暴力破解成本。</p>
 *
 * <p>典型用法：</p>
 * <pre>{@code
 * // 注册：存库前加密
 * user.setPassword(PasswordUtils.encryptPassword(rawPassword));
 *
 * // 登录：比对明文与库中的摘要
 * if (!PasswordUtils.matches(rawPassword, user.getPassword())) {
 *     throw new RuntimeException("密码错误");
 * }
 * }</pre>
 *
 * @author fast
 * @since 1.0
 */
public final class PasswordUtils {

    /**
     * BCrypt 编码器。
     *
     * <p>无状态、线程安全，作为静态常量复用一个实例即可，
     * 每次调用内部会自行生成随机盐，不会互相干扰。</p>
     */
    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder();

    /**
     * BCrypt 摘要的固定前缀。
     *
     * <p>Spring Security 生成的是 {@code $2a$}；Python 的 bcrypt 库生成的可能是
     * {@code $2b$}/{@code $2y$}，三种前缀在 BCrypt 算法上等价，可以互相比对。</p>
     */
    private static final String[] BCRYPT_PREFIXES = {"$2a$", "$2b$", "$2y$"};

    /**
     * 工具类不需要实例化。
     */
    private PasswordUtils() {
    }

    /**
     * 加密明文密码。
     *
     * @param rawPassword 明文密码，不能为 {@code null} 或空串
     * @return BCrypt 摘要（每次结果不同，因为盐是随机的）
     * @throws IllegalArgumentException 密码为空时抛出
     */
    public static String encryptPassword(String rawPassword) {
        if (rawPassword == null || rawPassword.isEmpty()) {
            throw new IllegalArgumentException("待加密的密码不能为空");
        }
        return ENCODER.encode(rawPassword);
    }

    /**
     * 校验明文密码是否与数据库中的密码匹配。
     *
     * <p>库中存的是 BCrypt 摘要时，走 {@link BCryptPasswordEncoder#matches}；
     * 若库中仍是历史遗留的明文密码，则退化为字符串比较。</p>
     *
     * <p>注意：明文比较只是为了兼容存量数据（比如早期注册的用户），
     * 新注册的用户一律写入 BCrypt 摘要；存量数据迁移完成后可以删掉这段退化逻辑。</p>
     *
     * @param rawPassword     用户提交的明文密码
     * @param encodedPassword 数据库中保存的密码（摘要或历史明文）
     * @return 匹配返回 {@code true}；任一参数为空或不匹配返回 {@code false}
     */
    public static boolean matches(String rawPassword, String encodedPassword) {
        if (rawPassword == null || rawPassword.isEmpty()
                || encodedPassword == null || encodedPassword.isEmpty()) {
            return false;
        }
        if (isBcrypt(encodedPassword)) {
            return ENCODER.matches(rawPassword, encodedPassword);
        }
        // 兼容历史明文数据
        return encodedPassword.equals(rawPassword);
    }

    /**
     * 判断一个存储值是否是 BCrypt 摘要。
     *
     * <p>可用于存量数据迁移：找出库中还是明文的账号，批量加密后回写。</p>
     *
     * @param encodedPassword 数据库中的密码字段值
     * @return 是 BCrypt 摘要返回 {@code true}
     */
    public static boolean isBcrypt(String encodedPassword) {
        if (encodedPassword == null) {
            return false;
        }
        for (String prefix : BCRYPT_PREFIXES) {
            if (encodedPassword.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }
}
