package com.fast.system.controller;

import com.fast.system.model.AjaxResult;
import com.fast.system.model.common.TableDataInfo;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;

/**
 * 控制器基类，统一封装接口的响应结果。
 *
 * <p>提供一组快捷方法，将 {@link AjaxResult} 的静态工厂方法包装为实例方法，
 * 使子类控制器可以直接通过 {@code success()} / {@code error()} 返回统一的 JSON 响应，
 * 无需在每个方法中重复书写 {@code AjaxResult.success(...)}。</p>
 *
 * <p>响应体结构由 {@link AjaxResult} 定义：</p>
 * <pre>
 * {
 *   "code": 200,          // 业务状态码，200 表示成功，500 表示失败
 *   "msg": "操作成功",     // 提示信息
 *   "data": {}            // 业务数据，仅当 data 不为 null 时才会出现该字段
 * }
 * </pre>
 *
 * <p>使用示例：</p>
 * <pre>
 * &#64;RestController
 * public class UserController extends BaseController {
 *
 *     &#64;PostMapping("/save")
 *     public AjaxResult save(&#64;RequestBody User user) {
 *         userService.save(user);
 *         return success("新增成功");
 *     }
 * }
 * </pre>
 *
 * <p>注意：本类仅为子类提供继承的快捷方法，自身不做实例化，
 * 因此没有添加 {@code @RestController} 等注解，也不会被 Spring 单独注册为 Bean。</p>
 *
 * @author fast
 * @since 1.0
 */
public class BaseController {

    /**
     * 分页默认每页条数：请求未指定 pageSize 时使用。
     */
    private static final int DEFAULT_PAGE_SIZE = 10;

    /**
     * 分页每页最大条数：防止前端传入过大的 pageSize 一次拉取整张表。
     */
    private static final int MAX_PAGE_SIZE = 500;

    /**
     * 返回操作成功的响应。
     *
     * <p>状态码为 200，提示信息为默认的“操作成功”，不携带业务数据。</p>
     *
     * @return 状态码为 200 的响应对象
     */
    public AjaxResult success() {
        return AjaxResult.success();
    }

    /**
     * 返回操作失败的响应。
     *
     * <p>状态码为 500，提示信息为默认的“操作失败”，不携带业务数据。</p>
     *
     * @return 状态码为 500 的响应对象
     */
    public AjaxResult error() {
        return AjaxResult.error();
    }

    /**
     * 返回携带自定义提示信息的成功响应。
     *
     * <p>状态码为 200，提示信息为传入的 {@code msg}，不携带业务数据。</p>
     *
     * @param msg 自定义提示信息，如“新增成功”
     * @return 状态码为 200 的响应对象
     */
    public AjaxResult success(String msg) {
        return AjaxResult.success(msg);
    }

    public AjaxResult success(Object data) {
        return AjaxResult.success(data);
    }


    /**
     * 返回携带自定义提示信息的失败响应。
     *
     * <p>状态码为 500，提示信息为传入的 {@code msg}，不携带业务数据。</p>
     *
     * @param msg 自定义提示信息，如“用户名已存在”
     * @return 状态码为 500 的响应对象
     */
    public AjaxResult error(String msg) {
        return AjaxResult.error(msg);
    }

    /**
     * 根据数据库影响行数返回响应。
     *
     * <p>常用于增删改操作：{@code rows} 大于 0 表示操作成功，返回状态码 200 的默认成功响应；
     * 否则表示操作未生效，返回状态码 500 的默认失败响应。</p>
     *
     * @param rows 数据库操作影响的行数
     * @return 影响行数大于 0 时返回成功响应，否则返回失败响应
     */
    protected AjaxResult toAjax(int rows) {
        return rows > 0 ? AjaxResult.success() : AjaxResult.error();
    }

    /**
     * 开启分页查询。
     * <p>
     * 作用：
     * 从当前请求的参数中取出 pageNum 与 pageSize，交给 PageHelper 记录下来，
     * 之后执行的第一条 MyBatis 查询会被自动改写成分页查询。
     * <p>
     * 执行流程：
     * 1. 通过 RequestContextHolder 拿到当前线程绑定的请求对象；
     * 2. 读取请求参数 pageNum（页码）与 pageSize（每页条数）；
     * 3. 调用 PageHelper.startPage 开启分页，并开启分页合理化。
     * <p>
     * 使用方式：
     * 在查询方法中，先调用本方法，再紧接着执行 Mapper 查询，顺序不能颠倒：
     * <p>
     * startPage();
     * List<User> list = userService.selectUserList(query);
     * return getDataTable(list);
     * <p>
     * 注意：
     * 1. PageHelper 基于 ThreadLocal 保存分页参数，因此只对同一线程内
     * 紧接着执行的那一条查询生效，查询结束后该参数会被自动清理；
     * 如果在 startPage 与查询之间插入了别的 SQL，会被误认为是要分页的那条；
     * 2. setReasonable(true) 表示开启分页合理化：
     * 页码小于 1 时按第 1 页处理，页码超过总页数时按最后一页处理，
     * 而不是直接返回空列表。注意“超过总页数”的判断依赖 count 查询结果，
     * 因此它是在统计出总数之后才生效的；
     * 3. 请求中的 pageNum / pageSize 允许缺省：参数为 null、空串、非数字或小于 1 时，
     * 分别回退到第 1 页与每页 10 条，避免 Integer.parseInt("") 直接抛 NumberFormatException；
     * 4. 单页条数做了上限保护（最多 500 条），防止前端传入过大的 pageSize 一次拉全表；
     * 5. RequestContextHolder 依赖当前线程处于 Web 请求上下文中，
     * 在定时任务、异步线程等场景调用会抛出 IllegalStateException。
     *
     * @throws IllegalStateException 当前线程不在 Web 请求上下文中时抛出
     */
    protected void startPage() {
        //1.取出当前请求对象：RequestContextHolder 中保存的是线程绑定的请求属性
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();

        //2.读取分页参数：为空（未传或传了空串）、非数字、小于 1 时一律使用默认值
        int pageNum = parsePageParam(request.getParameter("pageNum"), 1);
        int pageSize = parsePageParam(request.getParameter("pageSize"), DEFAULT_PAGE_SIZE);

        //3.单页条数上限保护：避免一次查询把整张表拉到内存
        pageSize = Math.min(pageSize, MAX_PAGE_SIZE);

        //4.开启分页并设置分页合理化（页码越界时自动归位到首页或末页）
        PageHelper.startPage(pageNum, pageSize).setReasonable(true);
    }

    /**
     * 解析分页参数。
     *
     * <p>前端在未选择分页时，经常会把参数传成空串（如 {@code ?pageNum=&pageSize=}），
     * 直接 {@code Integer.parseInt("")} 会抛 NumberFormatException，
     * 因此这里统一容错：null、空白、非数字、非正数全部回退到默认值。</p>
     *
     * @param value        请求参数原值
     * @param defaultValue 解析失败时使用的默认值
     * @return 解析出的正数，或默认值
     */
    private int parsePageParam(String value, int defaultValue) {
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            int parsed = Integer.parseInt(value.trim());
            return parsed > 0 ? parsed : defaultValue;
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /**
     * 把分页查询结果封装成前端表格所需的结构。
     * <p>
     * 作用：
     * 将 Mapper 查询得到的列表包装为 TableDataInfo，其中 rows 是当前页的数据，
     * total 是满足查询条件的总记录数，前端据此渲染分页控件并计算总页数。
     * <p>
     * 执行流程：
     * 1. 新建 TableDataInfo，设置状态码 200 与提示信息“查询成功”；
     * 2. 把当前页数据放入 rows；
     * 3. 通过 PageInfo 从列表中取出总记录数放入 total。
     * <p>
     * 响应示例：
     * {
     * "code": 200,
     * "msg": "查询成功",
     * "rows": [ ... ],     // 当前页的数据
     * "total": 100         // 满足条件的总记录数
     * }
     * <p>
     * 关于 total 的取值：
     * PageHelper 查询返回的列表本身就是一个 Page 对象（它继承了 ArrayList），
     * PageInfo 会从中读出 count 查询统计到的真实总条数；
     * 若传入的只是普通集合，PageInfo 会退化为取集合大小作为 total。
     * <p>
     * 注意：
     * 1. 本方法必须在 startPage 之后的那个查询上使用，
     * 否则 total 拿不到真实的总记录数，会退化为当前列表长度；
     * 2. 返回类型此处未带上泛型参数 TableDataInfo<T>，
     * 属于原始类型用法，编译时会有泛型擦除的告警，
     * 如需严谨可改为返回 TableDataInfo<T>；
     * 3. 响应中直接返回了实体对象，若实体含有密码等敏感字段，
     * 应改用不含敏感字段的视图对象（如 UserVo）再传入本方法。
     *
     * @param list 分页查询得到的当前页数据，不能为 null
     * @param <T>  列表中元素的数据类型
     * @return 封装了当前页数据与总记录数的表格数据对象
     */
    protected <T> TableDataInfo getDataTable(List<T> list) {
        //1.新建表格数据对象，设置状态码与提示信息
        TableDataInfo tableDataInfo = new TableDataInfo();
        tableDataInfo.setCode(200);
        tableDataInfo.setMsg("查询成功");

        //2.放入当前页的数据
        tableDataInfo.setRows(list);

        //3.取出总记录数：PageInfo 会从 PageHelper 返回的 Page 对象中读取 count 结果
        tableDataInfo.setTotal(new PageInfo<>(list).getTotal());

        //4.返回封装好的表格数据
        return tableDataInfo;
    }
}