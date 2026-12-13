package com.yu.common.constant;

/**
 * 缓存的key 常量
 * 
 * @author ruoyi
 */
public class CacheConstants
{
    /**
     * 登录用户 redis key
     */
    public static final String LOGIN_TOKEN_KEY = "login_tokens:";

    /**
     * 在线令牌索引集合（存放各 loginUser 的 token uuid），
     * 用于替代 refreshPermissionByRoleId 的 keys login_tokens:* 全量扫描（A3）。
     */
    public static final String LOGIN_TOKEN_INDEX_KEY = "login_tokens_index";

    /**
     * JWT 吊销名单（S-4）：value 为 true，TTL 覆盖令牌绝对有效期。
     * 新令牌使用 jti，旧令牌回退使用 login_user_key（会话 uuid）。
     */
    public static final String JWT_REVOKED_KEY = "jwt_revoked:";

    /**
     * 验证码 redis key
     */
    public static final String CAPTCHA_CODE_KEY = "captcha_codes:";

    /**
     * 参数管理 cache key
     */
    public static final String SYS_CONFIG_KEY = "sys_config:";

    /**
     * 字典管理 cache key
     */
    public static final String SYS_DICT_KEY = "sys_dict:";

    /**
     * 防重提交 redis key
     */
    public static final String REPEAT_SUBMIT_KEY = "repeat_submit:";

    /**
     * 限流 redis key
     */
    public static final String RATE_LIMIT_KEY = "rate_limit:";

    /**
     * 登录账户密码错误次数 redis key
     */
    public static final String PWD_ERR_CNT_KEY = "pwd_err_cnt:";

    /**
     * 用户信息缓存（按ID）
     */
    public static final String SYS_USER_ID_KEY = "sys_user:id:";

    /**
     * 用户信息缓存（按用户名）
     */
    public static final String SYS_USER_NAME_KEY = "sys_user:name:";

    /**
     * 用户缓存过期时间（分钟）
     */
    public static final int SYS_USER_CACHE_EXPIRATION = 30;

    /**
     * 系统配置缓存过期时间（分钟）
     */
    public static final int SYS_CONFIG_CACHE_EXPIRATION = 120;

    /**
     * 导出件归属登记 key（S-3）：下载目录是全局共享区，落盘时登记 {fileName -> 归属人}，
     * 下载时据此校验归属，避免任意登录用户猜名下载他人导出件
     */
    public static final String DOWNLOAD_OWNER_KEY = "download:owner:";

    /**
     * 导出件归属登记过期时间（分钟）：覆盖“导出→下载”的正常间隔，同时限定猜名窗口
     */
    public static final int DOWNLOAD_OWNER_EXPIRATION = 120;

    /**
     * Spring Cache 缓存名：当前学期，全年仅切换约两次，读多写极少
     */
    public static final String CACHE_CURRENT_SEMESTER = "current_semester";

    /**
     * Spring Cache 缓存名：学生课表，门户高频读；受选课/排课/开课三方影响，用短 TTL 自愈
     */
    public static final String CACHE_STUDENT_SCHEDULE = "student_schedule";

    /**
     * Spring Cache 缓存名：开课单条读，选课/抽签/改选反复按 id 命中容量
     */
    public static final String CACHE_COURSE_OFFERING = "course_offering";
}
