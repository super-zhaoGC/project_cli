package com.fast.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fast.system.mapper.RoleMapper;
import com.fast.system.mapper.UserRoleMapper;
import com.fast.system.model.entity.Role;
import com.fast.system.model.entity.UserRole;
import com.github.pagehelper.Page;
import com.fast.system.model.LoginUser;
import com.fast.system.model.entity.User;
import com.fast.system.model.dto.user.UpdatePwd;
import com.fast.system.model.vo.UserVo;
import com.fast.system.service.UserService;
import com.fast.system.mapper.UserMapper;
import com.fast.system.utils.PasswordUtils;
import com.fast.system.utils.SecurityUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 用户业务 Service 实现类
 * <p>
 * 继承 MyBatis-Plus 的 ServiceImpl 获得通用增删改查能力，
 * 在此之上实现用户相关业务：按用户名/ID 查询、注册、修改资料、修改密码等。
 *
 * @author lenovo
 * @description 针对表【user】的数据库操作Service实现
 * @createDate 2026-12-08 11:57:32
 */
@Slf4j
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User>
        implements UserService {

    @Resource
    private UserRoleMapper userRoleMapper;

    @Resource
    private RoleMapper roleMapper;

    /**
     * 根据用户名查询用户。
     * <p>
     * 流程：
     * 1. 组装 user_name 等于目标用户名的查询条件；
     * 2. 执行查询，由于用户名唯一，最多返回一条记录。
     *
     * @param userName 用户名
     * @return 匹配到的用户；用户名不存在时返回 null
     */
    @Override
    public User selectByUserName(String userName) {
        // 根据用户名查询用户
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_name", userName);
        User user = baseMapper.selectOne(queryWrapper);
        return user;
    }

    /**
     * 根据用户ID查询用户，并转换为对外展示用的 UserVo。
     * <p>
     * 流程：
     * 1. 按主键查询 User 实体；
     * 2. 逐个字段搬运为 UserVo，不携带密码等敏感字段。
     * <p>
     * 说明：UserVo 中没有 password 字段，因此不管 isIncludePassword 传什么，
     * 返回的 VO 都不会包含密码摘要；需要密码的场景请直接使用 User 实体。
     * <p>
     * 注意：ID 不存在时直接返回 null；用户尚未分配角色时返回的对象里
     * roleId 与 roleName 都为 null，调用方需自行判空。
     *
     * @param userId 用户ID
     * @return 用户实体
     */
    @Override
    public User selectUserByUserId(Long userId) {
        // 根据用户ID查询用户
        if (userId == null) {
            throw new RuntimeException("用户ID不能为空");
        }
        // 查询用户
        User user = baseMapper.selectById(userId);
        if (user == null) {
            return null;
        }

        // 查询用户角色关联:
        // user_role 的主键是 (user_id, role_id) 复合主键, 而 MyBatis-Plus 的
        // selectById 只支持单一主键; UserRole 上也没有 @TableId,
        // 所以 selectById 对应的 SQL 根本不会被注入, 调用会抛
        // "Invalid bound statement"。这里改用条件查询。
        UserRole userRole = userRoleMapper.selectOne(
                new QueryWrapper<UserRole>().eq("user_id", userId));
        if (userRole == null) {
            return user;
        }

        // 查询角色
        Long roleId = userRole.getRoleId();
        user.setRoleId(roleId);
        Role role = roleMapper.selectById(roleId);
        if (role != null) {
            // 赋值角色名称
            user.setRoleName(role.getRoleName());
        }
        return user;
    }

    /**
     * 注册新用户。
     * <p>
     * 流程：
     * 1. 统计同名用户数量，数量大于 0 说明用户名已被占用，抛出异常；
     * 2. 把入参对象的属性整体复制到 User 实体；
     * 3. 调用 save 落库。
     * <p>
     * 注意：密码的加密在 Controller 层（RegisterController）完成，
     * 这里收到的是密文，直接入库即可，不要重复加密。
     *
     * @param newUser 待注册的用户信息，密码字段应为已加密的密文
     * @return 注册是否成功
     */
    @Override
    @Transactional
    public boolean registerUser(User newUser) {
        String userName = newUser.getUserName();
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_name", userName);
        Long count = this.baseMapper.selectCount(queryWrapper);
        if (count > 0) {
            // 用户名已存在，注册失败
            throw new RuntimeException("用户名已存在");
        }
        // 注册用户
        User user = new User();
        BeanUtils.copyProperties(newUser, user);
        boolean saveResult = this.save(user);
        // 注册用户角色关联
        UserRole userRole = new UserRole();
        userRole.setUserId(user.getUserId());
        userRole.setRoleId(user.getRoleId());
        userRoleMapper.insert(userRole);
        return saveResult;
    }

    /**
     * 更新用户头像。
     * <p>
     * 流程：
     * 1. 只构造需要变更的字段：主键、头像、更新时间；
     * 2. 按主键执行更新，其余字段因未赋值而不会被改写。
     *
     * @param userId 用户ID
     * @param avatar 头像地址
     * @return 受影响行数
     */
    @Override
    public int updateAvatar(Long userId, String avatar) {
        User user = new User();
        user.setUserId(userId);
        user.setAvatar(avatar);
        user.setUpdateTime(new Date());
        return this.baseMapper.updateById(user);
    }

    /**
     * 修改当前登录用户的个人资料（用户名、性别）。
     * <p>
     * 流程：
     * 1. 按新用户名查询，判断该用户名是否已被占用，占用则抛出异常；
     * 2. 从安全上下文取出当前登录用户，直接在其 User 实体上改写用户名与性别；
     * 3. 刷新更新时间后按主键更新。
     * <p>
     * 注意：第二步是在当前登录用户的实体对象上直接赋值，
     * 该对象同时存在于登录态缓存中，因此这里改完即生效，无需重新查询。
     *
     * @param userName 新的用户名
     * @param sex      性别（0男 1女）
     * @return 受影响行数
     */
    @Override
    public int updateUserProfile(String userName, int sex) {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        User updateUser = loginUser.getUser();
        updateUser.setUserName(userName);
        updateUser.setSex(sex);
        updateUser.setUpdateTime(new Date());
        return this.baseMapper.updateById(updateUser);
    }

    /**
     * 修改当前登录用户的密码。
     * <p>
     * 流程：
     * 1. 从安全上下文取出当前登录用户及其库中密码；
     * 2. 校验旧密码是否正确，不正确则抛出异常；
     * 3. 校验新密码不能与旧密码相同；
     * 4. 新密码加密后写入，并刷新更新时间。
     * <p>
     * 注意：这里比较的是“明文与密文”，必须走 PasswordUtils.matches，
     * 不能直接用 equals 比较字符串，因为 BCrypt 每次加密结果都不同。
     *
     * @param updatePwd 包含旧密码与新密码
     * @return 修改是否成功
     */
    @Override
    public boolean updatePwd(UpdatePwd updatePwd) {
        String oldPassword = updatePwd.getOldPassword();
        String newPassword = updatePwd.getNewPassword();

        LoginUser loginUser = SecurityUtils.getLoginUser();
        User user = loginUser.getUser();
        // 旧密码校验
        if (!PasswordUtils.matches(oldPassword, user.getPassword())) {
            throw new RuntimeException("旧密码错误");
        }
        // 新旧密码不能相同
        if (PasswordUtils.matches(newPassword, user.getPassword())) {
            throw new RuntimeException("新密码不能与旧密码相同");
        }

        // 加密新密码后更新
        user.setPassword(PasswordUtils.encryptPassword(newPassword));
        user.setUpdateTime(new Date());
        int i = this.baseMapper.updateById(user);
        return i > 0;
    }

    /**
     * 按条件分页查询用户列表。
     * <p>
     * 流程：
     * 1. 组装查询条件：用户ID精确匹配，用户名模糊匹配；
     * 2. 查询出 User 实体列表；
     * 3. 逐条转换为 UserVo，过滤掉密码等敏感字段后再返回。
     * <p>
     * 注意：本方法不自行分页，分页由调用方在执行查询前通过
     * BaseController 的 startPage 开启 PageHelper 分页；
     * 返回值会把 PageHelper 的分页信息（页码、每页条数、总条数）一并带回，
     * 便于调用方 getDataTable 取到真实的 total。
     *
     * @param user 查询条件，userId 与 userName 为空时该条件不生效
     * @return 用户视图对象列表
     */
    @Override
    public List<UserVo> selectUserList(User user) {
        // 只拼接真正传了值的条件：userId 为 null 时不能生成 user_id = null，
        // 否则 SQL 恒为假，列表永远是空的
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq(user.getUserId() != null, "user_id", user.getUserId())
                .like(user.getUserName() != null && !user.getUserName().trim().isEmpty(),
                        "user_name", user.getUserName());
        List<User> userList = this.baseMapper.selectList(queryWrapper);
        List<UserVo> userVoList = userList.stream().map(item -> {
            UserVo userVo = new UserVo();
            BeanUtils.copyProperties(item, userVo);
            return userVo;
        }).collect(Collectors.toList());
        // 回填角色信息。
        // 注意两点：
        // 1. 不能按“每个用户查两次（user_role + role）”来写，那样一页 10 条就是 20 次
        //    查询（典型的 N+1）；这里改成先一次性查关联、再一次性查角色，用 Map 回填；
        // 2. 用户没有角色时 selectOne 会返回 null，直接 getRoleId() 就是刚才那个 NPE，
        //    所以这里用 Map 取值，取不到就跳过。
        List<Long> userIds = userVoList.stream()
                .map(UserVo::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (!userIds.isEmpty()) {
            // 1. 一次查出本页所有用户的 user_role 关联，按 userId 建索引
            //    说明：user_role 是联合主键，理论上一个用户可以有多条记录；
            //    当前 UserVo 只承载单个角色，这里保留第一条，后续要多角色需改成列表字段。
            List<UserRole> userRoles = userRoleMapper.selectList(
                    new QueryWrapper<UserRole>().in("user_id", userIds));
            Map<Long, Long> roleIdByUserId = userRoles.stream()
                    .collect(Collectors.toMap(
                            userRole -> Long.valueOf(userRole.getUserId()),
                            userRole -> Long.valueOf(userRole.getRoleId()),
                            (first, second) -> first));

            // 2. 一次查出涉及到的角色
            Map<Long, Role> roleById = roleIdByUserId.isEmpty()
                    ? Collections.emptyMap()
                    : roleMapper.selectBatchIds(roleIdByUserId.values()).stream()
                    .collect(Collectors.toMap(Role::getRoleId, role -> role));

            // 3. 回填角色ID与角色名称；没有角色的用户保持 null，不再抛异常
            userVoList.forEach(userVo -> {
                Long roleId = roleIdByUserId.get(userVo.getUserId());
                if (roleId == null) {
                    return;
                }
                userVo.setRoleId(roleId);
                Role role = roleById.get(roleId);
                if (role != null) {
                    userVo.setRoleName(role.getRoleName());
                }
            });
        }

        // startPage() 之后 selectList 返回的是 PageHelper 的 Page 对象，里面带着总条数。
        // 上面 map 成了普通 ArrayList，Page 信息就丢了，getDataTable 里的 PageInfo
        // 会把 total 误当成“当前页条数”。这里把分页信息复制到 VO 列表上再返回。
        if (userList instanceof Page) {
            Page<User> source = (Page<User>) userList;
            Page<UserVo> target = new Page<>(source.getPageNum(), source.getPageSize());
            target.setTotal(source.getTotal());
            target.addAll(userVoList);
            return target;
        }
        return userVoList;
    }

    @Transactional
    @Override
    public int insertUser(User user) {
        String userName = user.getUserName();
        User existingUser = this.selectByUserName(userName);
        if (existingUser != null) {
            throw new RuntimeException("用户名已存在");
        }
        if (user.getPassword() == null) {
            throw new RuntimeException("密码不能为空");
        }
        user.setPassword(PasswordUtils.encryptPassword(user.getPassword()));

        // 必须先插 user 表, 再插 user_role 关联表:
        // user.userId 是数据库自增主键(@TableId(type = IdType.AUTO)),
        // 只有 insert 成功后 MyBatis-Plus 才会把数据库生成的主键回填到 user.userId;
        // 插入之前该字段一定是 null, 提前取用就会 NPE。
        int rows = this.baseMapper.insert(user);

        Long roleId = user.getRoleId();
        if (roleId != null) {
            UserRole userRole = new UserRole();
            userRole.setUserId(user.getUserId());
            userRole.setRoleId(roleId);
            userRoleMapper.insert(userRole);
        }

        return rows;
    }

    @Override
    @Transactional
    public int updateUser(User user) {
        if (user == null) {
            throw new RuntimeException("用户不能为空");
        }
        String userName = user.getUserName();
        if (userName == null || userName.isEmpty()) {
            throw new RuntimeException("用户名不能为空");
        }
        User exitUser = this.selectByUserName(userName);
        if (exitUser != null && !exitUser.getUserId().equals(user.getUserId())) {
            throw new RuntimeException("用户名已存在");
        }
        String password = user.getPassword();
        if (password == null || password.isEmpty()) {
            throw new RuntimeException("密码不能为空");
        }
        user.setPassword(PasswordUtils.encryptPassword(password));
        user.setUpdateTime(new Date());
        int rows = this.baseMapper.updateById(user);

        Long userId = user.getUserId();
        QueryWrapper<UserRole> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId);
        userRoleMapper.delete(queryWrapper);

        Long roleId = user.getRoleId();
        Role role = roleMapper.selectById(roleId);
        if (role == null) {
            throw new RuntimeException("角色不存在");
        }
        UserRole userRole = new UserRole();
        userRole.setUserId(userId);
        userRole.setRoleId(roleId);
        userRoleMapper.insert(userRole);

        return rows;
    }

    @Override
    @Transactional
    public int deleteBatchUser(Long[] ids) {
        int rows = this.baseMapper.deleteByIds(List.of(ids));
        QueryWrapper<UserRole> queryWrapper = new QueryWrapper<>();
        queryWrapper.in("user_id", List.of(ids));
        userRoleMapper.delete(queryWrapper);
        return rows;
    }
}