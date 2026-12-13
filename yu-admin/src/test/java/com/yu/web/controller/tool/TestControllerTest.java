package com.yu.web.controller.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import com.yu.common.core.domain.response.AjaxResult;

/**
 * 演示用用户接口单元测试（G5 覆盖率爬坡 · V6.44 · yu-admin）。
 *
 * <p>{@code /test/user} 是 RuoYi 遗留的内存版增删改查演示端点（已收紧为仅 admin 角色）。
 * 它没有持久层，值全部存在静态 Map 里，因此这里按「先查、再增、改、删」的顺序串起来测，
 * 用 ID 99 这条独立记录做写操作，避免污染 1/2 两条演示数据。</p>
 *
 * @author G5
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@SuppressWarnings("unchecked")
class TestControllerTest
{
    private final TestController controller = new TestController();

    @Test
    @Order(1)
    @DisplayName("列表与详情：命中返回实体，未命中返回「用户不存在」")
    void listAndGet()
    {
        AjaxResult list = controller.userList();
        List<UserEntity> data = (List<UserEntity>) list.get(AjaxResult.DATA_TAG);
        assertNotNull(data);
        assertEquals(2, data.size());
        assertEquals("admin", data.get(0).getUsername());
        assertEquals("15888888888", data.get(0).getMobile());

        AjaxResult admin = controller.getUser(1);
        UserEntity adminUser = (UserEntity) admin.get(AjaxResult.DATA_TAG);
        assertEquals(1, adminUser.getUserId());
        assertEquals("admin123", adminUser.getPassword());

        assertEquals("用户不存在", controller.getUser(999).get(AjaxResult.MSG_TAG));
    }

    @Test
    @Order(2)
    @DisplayName("新增：空对象与缺 ID 被拒，带 ID 的记录可查回")
    void save()
    {
        assertEquals("用户ID不能为空", controller.save(null).get(AjaxResult.MSG_TAG));
        assertEquals("用户ID不能为空", controller.save(new UserEntity()).get(AjaxResult.MSG_TAG));

        UserEntity user = new UserEntity();
        user.setUserId(99);
        user.setUsername("tester");
        user.setPassword("pwd");
        user.setMobile("13900139000");
        assertEquals(200, code(controller.save(user)));

        UserEntity saved = (UserEntity) controller.getUser(99).get(AjaxResult.DATA_TAG);
        assertEquals("tester", saved.getUsername());
    }

    @Test
    @Order(3)
    @DisplayName("更新：空对象/缺 ID/不存在的用户被拒，存在则覆盖")
    void update()
    {
        assertEquals("用户ID不能为空", controller.update(null).get(AjaxResult.MSG_TAG));
        assertEquals("用户ID不能为空", controller.update(new UserEntity()).get(AjaxResult.MSG_TAG));

        UserEntity unknown = new UserEntity();
        unknown.setUserId(777);
        assertEquals("用户不存在", controller.update(unknown).get(AjaxResult.MSG_TAG));

        UserEntity changed = new UserEntity();
        changed.setUserId(99);
        changed.setUsername("tester2");
        assertEquals(200, code(controller.update(changed)));
        UserEntity updated = (UserEntity) controller.getUser(99).get(AjaxResult.DATA_TAG);
        assertEquals("tester2", updated.getUsername());
    }

    @Test
    @Order(4)
    @DisplayName("删除：存在则移除，重复删除返回「用户不存在」")
    void delete()
    {
        assertEquals(200, code(controller.delete(99)));
        assertEquals("用户不存在", controller.delete(99).get(AjaxResult.MSG_TAG));
    }

    private int code(AjaxResult result)
    {
        return ((Number) result.get(AjaxResult.CODE_TAG)).intValue();
    }
}
