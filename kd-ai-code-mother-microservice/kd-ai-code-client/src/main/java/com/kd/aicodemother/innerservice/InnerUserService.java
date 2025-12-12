package com.kd.aicodemother.innerservice;

import com.kd.aicodemother.constant.UserConstant;
import com.kd.aicodemother.exception.BusinessException;
import com.kd.aicodemother.exception.ErrorCode;
import com.kd.aicodemother.model.entity.User;
import com.kd.aicodemother.model.vo.UserVO;
import jakarta.servlet.http.HttpServletRequest;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;

/**
 * InnerUserService
 *
 * @author KD
 */
public interface InnerUserService {

    List<User> listByIds(Collection<? extends Serializable> ids);

    User getById(Serializable id);

    UserVO getUserVO(User user);

    // 静态方法，避免跨服务调用
    static User getLoginUser(HttpServletRequest request) {
        Object userObj = request.getSession().getAttribute(UserConstant.USER_LOGIN_STATE);
        User currentUser = (User) userObj;
        if (currentUser == null || currentUser.getId() == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        return currentUser;
    }
}