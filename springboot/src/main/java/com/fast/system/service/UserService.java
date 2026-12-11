package com.fast.system.service;

import com.fast.system.model.entity.User;
import com.baomidou.mybatisplus.extension.service.IService;
import com.fast.system.model.dto.user.UpdatePwd;
import com.fast.system.model.vo.UserVo;

import java.util.List;

/**
 * @author lenovo
 * @description 针对表【user】的数据库操作Service
 * @createDate 2026-12-08 11:57:32
 */
public interface UserService extends IService<User> {
    public User selectByUserName(String userName);

    User selectUserByUserId(Long userId);

    boolean registerUser(User newUser);

    int updateAvatar(Long userId, String avatar);

    int updateUserProfile(String userName, int sex);

    boolean updatePwd(UpdatePwd updatePwd);

    List<UserVo> selectUserList(User user);

    int insertUser(User user);

    int updateUser(User user);

    int deleteBatchUser(Long[] ids);
}
