package com.fast.system.model;

import java.util.HashMap;

/**
 * 统一 Ajax 请求响应封装类。
 *
 * <p>继承 {@link HashMap} 而不是直接实现 {@link java.util.Map} 接口，是为了让返回值可以直接被
 * Jackson 序列化为扁平的 JSON 对象，无需额外的转换层；同时借助 HashMap 的可扩展性，
 * 允许在响应中追加任意自定义字段。</p>
 *
 * <p>响应体结构如下：</p>
 * <pre>
 * {
 *   "code": 200,          // 业务状态码，200 表示成功，500 表示失败
 *   "msg": "操作成功",     // 提示信息
 *   "data": {}            // 业务数据，仅当 data 不为 null 时才会出现该字段
 * }
 * </pre>
 *
 * <p>注意：{@code data} 为 {@code null} 时不会写入 Map，因此序列化后的 JSON 中
 * 不包含 {@code data} 键，前端取值时需要做空值兼容处理。</p>
 *
 * <p>该类继承自 {@link HashMap}，本身<b>不是线程安全的</b>，
 * 每次请求都应通过静态工厂方法 {@code success()} / {@code error()} 创建新实例，
 * 不要将其作为共享的成员变量缓存复用。</p>
 *
 * <p>使用示例：</p>
 * <pre>
 * &#64;GetMapping("/list")
 * public AjaxResult list() {
 *     return AjaxResult.success(listService.list());
 * }
 *
 * &#64;PostMapping("/save")
 * public AjaxResult save(@RequestBody User user) {
 *     userService.save(user);
 *     return AjaxResult.success("新增成功");
 * }
 * </pre>
 *
 * @author fast
 * @since 1.0
 */
public class AjaxResult extends HashMap<String, Object> {

    /**
     * 构造一个空的响应对象。
     *
     * <p>此时响应体中不包含任何键值对，适用于调用方完全自行组装内容、
     * 或仅依赖 {@link #put(String, Object)} 链式填充的场景。</p>
     */
    public AjaxResult() {

    }

    /**
     * 构造一个只包含状态码和提示信息的响应对象，不携带业务数据。
     *
     * @param code 业务状态码，成功为 200，失败为 500
     * @param msg  提示信息
     */
    public AjaxResult(int code, String msg) {
        super.put("code", code);
        super.put("msg", msg);
    }

    /**
     * 构造一个包含状态码、提示信息和业务数据的响应对象。
     *
     * <p>当 {@code data} 为 {@code null} 时不会设置 {@code data} 键，
     * 保证响应 JSON 中不会出现多余的 {@code "data": null} 字段。</p>
     *
     * @param code 业务状态码
     * @param msg  提示信息
     * @param data 业务数据，允许为 {@code null}
     */
    public AjaxResult(int code, String msg, Object data) {
        super.put("code", code);
        super.put("msg", msg);
        if (data != null) {
            super.put("data", data);
        }
    }

    /**
     * 返回一个成功的响应，并携带指定的提示信息与业务数据。
     *
     * <p>这是所有 {@code success} 方法的核心实现，其余重载最终均委托到本方法。</p>
     *
     * @param msg  提示信息
     * @param data 业务数据，允许为 {@code null}
     * @return 状态码为 200 的响应对象
     */
    public static AjaxResult success(String msg, Object data) {
        return new AjaxResult(200, msg, data);
    }

    /**
     * 返回一个只包含状态码和默认提示信息的成功响应。
     *
     * @return 状态码为 200、提示信息为“操作成功”的响应对象
     */
    public static AjaxResult success() {
        return AjaxResult.success("操作成功");
    }

    /**
     * 返回一个携带业务数据的成功响应，提示信息使用默认值“操作成功”。
     *
     * <p>注意：当传入的实参静态类型为 {@link String} 时，Java 编译器会优先匹配
     * {@link #success(String)} 而非本方法，即 {@code success("新增成功")} 表示的是
     * <b>自定义提示信息</b>而非业务数据。</p>
     *
     * @param data 业务数据，允许为 {@code null}
     * @return 状态码为 200、提示信息为“操作成功”的响应对象
     */
    public static AjaxResult success(Object data) {
        return AjaxResult.success("操作成功", data);
    }

    /**
     * 返回一个只携带指定提示信息的成功响应，不包含业务数据。
     *
     * @param msg 提示信息
     * @return 状态码为 200 的响应对象
     */
    public static AjaxResult success(String msg) {
        return AjaxResult.success(msg, null);
    }

    /**
     * 返回一个只包含状态码和默认提示信息的失败响应。
     *
     * @return 状态码为 500、提示信息为“操作失败”的响应对象
     */
    public static AjaxResult error() {
        return AjaxResult.error("操作失败");
    }

    /**
     * 返回一个只携带指定提示信息的失败响应，不包含业务数据。
     *
     * @param msg 提示信息
     * @return 状态码为 500 的响应对象
     */
    public static AjaxResult error(String msg) {
        return AjaxResult.error(msg, null);
    }

    /**
     * 返回一个携带提示信息与业务数据的失败响应。
     *
     * @param msg  提示信息
     * @param data 业务数据（例如具体的校验错误详情），允许为 {@code null}
     * @return 状态码为 500 的响应对象
     */
    public static AjaxResult error(String msg, Object data) {
        return new AjaxResult(500, msg, data);
    }

    /**
     * 返回一个使用自定义业务状态码的失败响应。
     *
     * <p>适用于需要区分具体失败类型的场景，例如：</p>
     * <ul>
     *     <li>{@code error(401, "登录已过期")} —— 未认证</li>
     *     <li>{@code error(403, "没有操作权限")} —— 无权限</li>
     *     <li>{@code error(1001, "库存不足")} —— 自定义业务码</li>
     * </ul>
     *
     * @param code 业务状态码
     * @param msg  提示信息
     * @return 携带自定义状态码的响应对象
     */
    public static AjaxResult error(int code, String msg) {
        return new AjaxResult(code, msg, null);
    }

    /**
     * 覆盖 {@link HashMap#put(String, Object)}，将返回值类型收窄为 {@code AjaxResult}，
     * 以支持链式调用。
     *
     * <p>用法示例：{@code AjaxResult.success().put("total", 100)}。</p>
     *
     * <p>注意：该方法覆写了 {@link java.util.Map#put(Object, Object)} 的契约
     * （后者返回被覆盖的旧值），因此不应当依赖其返回值来获取旧值。</p>
     *
     * @param key   键名
     * @param value 键值
     * @return 当前响应对象本身（this），用于链式调用
     */
    @Override
    public AjaxResult put(String key, Object value) {
        super.put(key, value);
        return this;
    }
}