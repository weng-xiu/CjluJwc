package com.yu.system.service.impl;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.exception.ServiceException;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.common.utils.text.StringUtils;
import com.yu.common.utils.bean.BeanValidators;
import com.yu.system.mapper.SysUserMapper;
import com.yu.system.service.impl.SysConfigServiceImpl;
import com.yu.system.service.impl.SysDeptServiceImpl;

import jakarta.validation.Validator;

/**
 * 用户 Excel 导入编排（A-9：从 {@link SysUserServiceImpl} 拆出）。
 *
 * @author yu
 */
final class SysUserImportSupport
{
    private static final Logger log = LoggerFactory.getLogger(SysUserImportSupport.class);

    private SysUserImportSupport()
    {
    }

    /**
     * 导入用户数据。
     */
    static String importUser(SysUserServiceImpl service, SysUserMapper userMapper, SysConfigServiceImpl configService,
            SysDeptServiceImpl deptService, Validator validator, List<SysUser> userList, Boolean isUpdateSupport,
            String operName)
    {
        if (StringUtils.isNull(userList) || userList.size() == 0)
        {
            throw new ServiceException("导入用户数据不能为空！");
        }
        int successNum = 0;
        int failureNum = 0;
        StringBuilder successMsg = new StringBuilder();
        StringBuilder failureMsg = new StringBuilder();
        for (SysUser user : userList)
        {
            try
            {
                boolean isExist = checkImportUserExists(userMapper, user);
                if (!isExist)
                {
                    successNum += importNewUser(userMapper, configService, deptService, validator, user, operName,
                            successMsg);
                }
                else if (isUpdateSupport)
                {
                    successNum += importUpdateUser(service, userMapper, deptService, validator, user, operName,
                            successMsg);
                }
                else
                {
                    failureNum++;
                    failureMsg.append("<br/>").append(failureNum).append("、账号 ").append(user.getUserName())
                            .append(" 已存在");
                }
            }
            catch (Exception e)
            {
                failureNum++;
                String msg = "<br/>" + failureNum + "、账号 " + user.getUserName() + " 导入失败：";
                failureMsg.append(msg).append(e.getMessage());
                log.error(msg, e);
            }
        }
        return buildImportResult(successNum, failureNum, successMsg, failureMsg);
    }

    private static boolean checkImportUserExists(SysUserMapper userMapper, SysUser user)
    {
        return StringUtils.isNotNull(userMapper.selectUserByUserName(user.getUserName()));
    }

    private static int importNewUser(SysUserMapper userMapper, SysConfigServiceImpl configService,
            SysDeptServiceImpl deptService, Validator validator, SysUser user, String operName, StringBuilder successMsg)
    {
        BeanValidators.validateWithException(validator, user);
        deptService.checkDeptDataScope(user.getDeptId());
        String password = configService.selectConfigByKey("sys.user.initPassword");
        user.setPassword(SecurityUtils.encryptPassword(password));
        user.setCreateBy(operName);
        userMapper.insertUser(user);
        successMsg.append("<br/>").append("账号 ").append(user.getUserName()).append(" 导入成功");
        return 1;
    }

    private static int importUpdateUser(SysUserServiceImpl service, SysUserMapper userMapper,
            SysDeptServiceImpl deptService, Validator validator, SysUser user, String operName, StringBuilder successMsg)
    {
        SysUser u = userMapper.selectUserByUserName(user.getUserName());
        BeanValidators.validateWithException(validator, user);
        service.checkUserAllowed(u);
        service.checkUserDataScope(u.getUserId());
        deptService.checkDeptDataScope(user.getDeptId());
        user.setUserId(u.getUserId());
        user.setDeptId(u.getDeptId());
        user.setUpdateBy(operName);
        userMapper.updateUser(user);
        service.clearUserCache(user.getUserId(), user.getUserName());
        successMsg.append("<br/>").append("账号 ").append(user.getUserName()).append(" 更新成功");
        return 1;
    }

    private static String buildImportResult(int successNum, int failureNum, StringBuilder successMsg,
            StringBuilder failureMsg)
    {
        if (failureNum > 0)
        {
            failureMsg.insert(0, "很抱歉，导入失败！共 " + failureNum + " 条数据格式不正确，错误如下：");
            throw new ServiceException(failureMsg.toString());
        }
        else
        {
            successMsg.insert(0, "恭喜您，数据已全部导入成功！共 " + successNum + " 条，数据如下：");
        }
        return successMsg.toString();
    }
}
