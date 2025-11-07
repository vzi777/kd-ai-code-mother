package com.kd.aicodemother.service;

import com.kd.aicodemother.model.dto.user.UserQueryRequest;
import com.kd.aicodemother.model.vo.LoginUserVO;
import com.kd.aicodemother.model.vo.UserVO;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import com.kd.aicodemother.model.entity.User;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

/**
 *  服务层。
 *
 * @author kd
 */
public interface UserService extends IService<User> {

    /**
     * 用户注册
     *
     * @param userAccount   用户账户
     * @param userPassword  用户密码
     * @param checkPassword 校验密码
     * @return 新用户 id
     */
    long userRegister(String userAccount, String userPassword, String checkPassword);

    /**
     * 加密密码
     * @param userPassword 原密码
     * @return 加密后密码
     */
    String getEncryptPassword(String userPassword);

    /**
     * 获取脱敏的已登录用户信息
     *
     * @return
     */
    LoginUserVO getLoginUserVO(User user);

    /**
     * 用户登录
     *
     * @param userAccount  用户账户
     * @param userPassword 用户密码
     * @param request
     * @return 脱敏后的用户信息
     */
    LoginUserVO userLogin(String userAccount, String userPassword, HttpServletRequest request);

    /**
     * 获取当前登录用户
     *
     * @param request
     * @return
     */
    User getLoginUser(HttpServletRequest request);

    /**
     * 用户注销
     *
     * @param request
     * @return
     */
    boolean userLogout(HttpServletRequest request);

    /**
     * 原用户对象转换为脱敏后的用户对象
     * @param user 原用户对象
     * @return 脱敏后用户对象
     */
    UserVO getUserVO(User user);

    /**
     * 批量将原用户对象转换为脱敏后的用户对象
     * @param userList 原用户对象集合
     * @return 脱敏后用户对象集合
     */
    List<UserVO> getUserVOList(List<User> userList);

    /**
     * 构造查询包装器
     * @param userQueryRequest 查询参数
     * @return 查询包装器
     */
    QueryWrapper getQueryWrapper(UserQueryRequest userQueryRequest);
}
