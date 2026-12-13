package com.yu.common.utils.bean;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Bean 工具类
 * 
 * @author ruoyi
 */
public class BeanUtils extends org.springframework.beans.BeanUtils
{
    private static final Logger log = LoggerFactory.getLogger(BeanUtils.class);

    /**
     * Bean属性复制工具方法。
     * 
     * @param dest 目标对象
     * @param src 源对象
     */
    public static void copyBeanProp(Object dest, Object src)
    {
        try
        {
            copyProperties(src, dest);
        }
        catch (Exception e)
        {
            log.error("Bean 属性复制失败 source={}, dest={}", src == null ? null : src.getClass().getName(),
                    dest == null ? null : dest.getClass().getName(), e);
        }
    }
}
