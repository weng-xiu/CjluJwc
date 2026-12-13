package com.yu.tpm.service.impl;

import java.util.List;
import com.yu.common.annotation.DataScope;
import com.yu.common.exception.ServiceException;
import com.yu.common.utils.date.DateUtils;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.common.utils.text.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yu.tpm.mapper.TpmTrainingPlanMapper;
import com.yu.tpm.mapper.TpmCreditStructureMapper;
import com.yu.tpm.mapper.TpmCourseLibraryMapper;
import com.yu.tpm.domain.TpmTrainingPlan;
import com.yu.tpm.domain.TpmCreditStructure;
import com.yu.tpm.domain.TpmCourseLibrary;
import com.yu.tpm.domain.dto.PlanImportRow;
import com.yu.tpm.service.ITpmCourseLibraryService;
import com.yu.tpm.service.ITpmCreditStructureService;
import com.yu.tpm.service.ITpmPlanSnapshotService;
import com.yu.tpm.service.ITpmTrainingPlanService;

/**
 * 人才培养方案Service业务层处理
 * 
 * @author ruoyi
 * @date 2026-05-09
 */
@Service
public class TpmTrainingPlanServiceImpl implements ITpmTrainingPlanService 
{
    private static final Logger log = LoggerFactory.getLogger(TpmTrainingPlanServiceImpl.class);

    @Autowired
    private TpmTrainingPlanMapper tpmTrainingPlanMapper;

    @Autowired
    private TpmCreditStructureMapper tpmCreditStructureMapper;

    @Autowired
    private TpmCourseLibraryMapper tpmCourseLibraryMapper;

    @Autowired
    private ITpmCourseLibraryService tpmCourseLibraryService;

    @Autowired
    private ITpmCreditStructureService tpmCreditStructureService;

    @Autowired
    private ITpmPlanSnapshotService tpmPlanSnapshotService;

    @Override
    public TpmTrainingPlan selectTpmTrainingPlanByPlanId(Long planId)
    {
        return tpmTrainingPlanMapper.selectTpmTrainingPlanByPlanId(planId);
    }

    @Override
    @DataScope(deptAlias = "d")
    public List<TpmTrainingPlan> selectTpmTrainingPlanList(TpmTrainingPlan tpmTrainingPlan)
    {
        return tpmTrainingPlanMapper.selectTpmTrainingPlanList(tpmTrainingPlan);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public int insertTpmTrainingPlan(TpmTrainingPlan tpmTrainingPlan)
    {
        // T3：新建方案未指定版本号时默认 V1
        if (StringUtils.isBlank(tpmTrainingPlan.getVersion()))
        {
            tpmTrainingPlan.setVersion("V1");
        }
        tpmTrainingPlan.setCreateTime(DateUtils.getNowDate());
        return tpmTrainingPlanMapper.insertTpmTrainingPlan(tpmTrainingPlan);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public int updateTpmTrainingPlan(TpmTrainingPlan tpmTrainingPlan)
    {
        // T3：已发布方案锁定，不允许编辑（含 savePlanWithChildren 的更新分支）
        if (tpmTrainingPlan.getPlanId() != null)
        {
            checkNotPublished(tpmTrainingPlan.getPlanId());
        }
        tpmTrainingPlan.setUpdateTime(DateUtils.getNowDate());
        return tpmTrainingPlanMapper.updateTpmTrainingPlan(tpmTrainingPlan);
    }

    /**
     * T3：校验方案未处于已发布状态，已发布则拒绝修改/删除
     */
    private void checkNotPublished(Long planId)
    {
        TpmTrainingPlan db = tpmTrainingPlanMapper.selectTpmTrainingPlanByPlanId(planId);
        if (db == null)
        {
            throw new ServiceException("培养方案不存在或已删除");
        }
        if ("1".equals(db.getPublishStatus()))
        {
            throw new ServiceException("培养方案【" + db.getPlanName() + "】已发布，不允许编辑或删除；如需修改请先复制新版本");
        }
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public int deleteTpmTrainingPlanByPlanId(Long planId)
    {
        checkCanDelete(planId);
        return tpmTrainingPlanMapper.deleteTpmTrainingPlanByPlanId(planId);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public int deleteTpmTrainingPlanByPlanIds(Long[] planIds)
    {
        for (Long planId : planIds)
        {
            checkCanDelete(planId);
        }
        return tpmTrainingPlanMapper.deleteTpmTrainingPlanByPlanIds(planIds);
    }

    /**
     * 删除前级联校验：不允许存在学分结构或课程；T3：已发布方案不允许删除
     */
    private void checkCanDelete(Long planId)
    {
        checkNotPublished(planId);
        TpmCreditStructure structQuery = new TpmCreditStructure();
        structQuery.setPlanId(planId);
        List<TpmCreditStructure> structures = tpmCreditStructureMapper.selectTpmCreditStructureList(structQuery);
        if (structures != null && !structures.isEmpty())
        {
            throw new ServiceException("该培养方案下存在学分结构，不允许删除");
        }
        TpmCourseLibrary courseQuery = new TpmCourseLibrary();
        courseQuery.setPlanId(planId);
        List<TpmCourseLibrary> courses = tpmCourseLibraryMapper.selectTpmCourseLibraryList(courseQuery);
        if (courses != null && !courses.isEmpty())
        {
            throw new ServiceException("该培养方案下存在课程，不允许删除");
        }
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public int publishTrainingPlan(Long planId)
    {
        // T3：发布前校验——存在性/重复发布/同专业同学年冲突
        TpmTrainingPlan db = tpmTrainingPlanMapper.selectTpmTrainingPlanByPlanId(planId);
        if (db == null)
        {
            throw new ServiceException("培养方案不存在或已删除");
        }
        if ("1".equals(db.getPublishStatus()))
        {
            throw new ServiceException("该方案已是发布状态，无需重复发布");
        }
        if (db.getMajorId() != null)
        {
            int conflict = tpmTrainingPlanMapper.countPublishedConflict(db.getMajorId(), db.getPlanYear(), planId);
            if (conflict > 0)
            {
                throw new ServiceException("同专业同学年（" + db.getPlanYear() + "）已存在其他已发布方案，不允许重复发布；请先废止旧方案或使用版本复制");
            }
        }
        TpmTrainingPlan plan = new TpmTrainingPlan();
        plan.setPlanId(planId);
        plan.setPublishStatus("1");
        plan.setPublishDate(DateUtils.getNowDate());
        plan.setUpdateTime(DateUtils.getNowDate());
        // T3：存量数据版本号补齐
        if (StringUtils.isBlank(db.getVersion()))
        {
            plan.setVersion("V1");
        }
        int rows = tpmTrainingPlanMapper.updateTpmTrainingPlan(plan);
        // F2：发布成功即生成不可变版本快照（实质内容指纹 + 学分结构/课程清单定格 JSON），
        //     供毕业审核按历史版本比对。快照构建失败不阻断发布主流程，仅记录。
        if (rows > 0)
        {
            try
            {
                db.setPublishStatus("1");
                db.setPublishDate(plan.getPublishDate());
                if (StringUtils.isBlank(db.getVersion()))
                {
                    db.setVersion("V1");
                }
                tpmPlanSnapshotService.createSnapshotOnPublish(db);
            }
            catch (Exception e)
            {
                // 发布事实已落库，快照为可追溯附加物；记录错误但避免回滚发布
                log.error("F2 方案版本快照生成失败 planId={}", planId, e);
            }
        }
        return rows;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public int deprecateTrainingPlan(Long planId)
    {
        TpmTrainingPlan plan = new TpmTrainingPlan();
        plan.setPlanId(planId);
        plan.setPublishStatus("2");
        plan.setUpdateTime(DateUtils.getNowDate());
        return tpmTrainingPlanMapper.updateTpmTrainingPlan(plan);
    }

    /**
     * T3：复制培养方案（含课程与学分结构子表）为新草稿版本，版本号自动递增。
     */
    @Transactional(rollbackFor = Exception.class)
    @Override
    public Long copyTrainingPlan(Long planId)
    {
        TpmTrainingPlan src = tpmTrainingPlanMapper.selectTpmTrainingPlanByPlanId(planId);
        if (src == null)
        {
            throw new ServiceException("待复制的培养方案不存在或已删除");
        }
        String operator;
        try
        {
            operator = SecurityUtils.getUsername();
        }
        catch (Exception e)
        {
            // empty-catch-ok: 系统任务无登录上下文时按审计约定回退 system
            operator = "system";
        }

        // 1. 复制主表：重置为草稿、版本号递增
        TpmTrainingPlan copy = new TpmTrainingPlan();
        copy.setPlanName(src.getPlanName());
        copy.setMajorId(src.getMajorId());
        copy.setDeptId(src.getDeptId());
        copy.setEducationLevel(src.getEducationLevel());
        copy.setPlanYear(src.getPlanYear());
        copy.setTotalCredits(src.getTotalCredits());
        copy.setPublishStatus("0");
        String newVersion = TpmPlanVersionSupport.nextVersion(
                TpmPlanVersionSupport.maxVersionOfSiblings(tpmTrainingPlanMapper, src));
        copy.setVersion(newVersion);
        copy.setStatus("0");
        copy.setRemark(src.getRemark());
        copy.setCreateBy(operator);
        tpmTrainingPlanMapper.insertTpmTrainingPlan(copy);
        Long newPlanId = copy.getPlanId();

        // 2. 复制课程子表（作为新记录挂到新方案）
        TpmCourseLibrary courseQuery = new TpmCourseLibrary();
        courseQuery.setPlanId(planId);
        List<TpmCourseLibrary> courses = tpmCourseLibraryMapper.selectTpmCourseLibraryList(courseQuery);
        if (courses != null)
        {
            for (TpmCourseLibrary course : courses)
            {
                course.setCourseId(null);
                course.setPlanId(newPlanId);
                // 复制课程编码加版本后缀（MATH101 -> MATH101-V2），避免撞课程库编码唯一校验
                if (StringUtils.isNotBlank(course.getCourseCode()))
                {
                    course.setCourseCode(course.getCourseCode().replaceAll("-V\\d+$", "") + "-" + newVersion);
                }
                course.setCreateBy(operator);
                tpmCourseLibraryService.insertTpmCourseLibrary(course);
            }
        }

        // 3. 复制学分结构子表
        TpmCreditStructure structQuery = new TpmCreditStructure();
        structQuery.setPlanId(planId);
        List<TpmCreditStructure> structures = tpmCreditStructureMapper.selectTpmCreditStructureList(structQuery);
        if (structures != null)
        {
            for (TpmCreditStructure struct : structures)
            {
                struct.setStructId(null);
                struct.setPlanId(newPlanId);
                struct.setCreateBy(operator);
                tpmCreditStructureService.insertTpmCreditStructure(struct);
            }
        }
        return newPlanId;
    }
    @Transactional(rollbackFor = Exception.class)
    @Override
    public int savePlanWithChildren(TpmTrainingPlan plan, List<TpmCourseLibrary> courseList, List<TpmCreditStructure> creditList)
    {
        int rows;
        if (plan.getPlanId() == null)
        {
            rows = insertTpmTrainingPlan(plan);
        }
        else
        {
            rows = updateTpmTrainingPlan(plan);
        }
        if (courseList != null)
        {
            for (TpmCourseLibrary course : courseList)
            {
                course.setPlanId(plan.getPlanId());
                if (course.getStatus() == null)
                {
                    course.setStatus("0");
                }
                if (course.getCourseId() == null)
                {
                    tpmCourseLibraryService.insertTpmCourseLibrary(course);
                }
                else
                {
                    tpmCourseLibraryService.updateTpmCourseLibrary(course);
                }
            }
        }
        if (creditList != null)
        {
            for (TpmCreditStructure credit : creditList)
            {
                credit.setPlanId(plan.getPlanId());
                if (credit.getStatus() == null)
                {
                    credit.setStatus("0");
                }
                if (credit.getStructId() == null)
                {
                    tpmCreditStructureService.insertTpmCreditStructure(credit);
                }
                else
                {
                    tpmCreditStructureService.updateTpmCreditStructure(credit);
                }
            }
        }
        return rows;
    }

    /**
     * P7：培养方案 Excel 导入。
     * 逐行校验（必填 → 专业编码存在 → 课程编码存在），业务键=专业+年份+学历层次；
     * 新行建为草稿(V1)，已存在且 updateSupport 时仅允许覆盖未发布方案；课程清单按编码挂接 plan_id。
     * 部分失败不回滚已成功行，返回逐行报告。
     */
    @Override
    public String importPlan(List<PlanImportRow> rows, String operName, boolean updateSupport)
    {
        return TpmPlanImportSupport.importPlan(tpmTrainingPlanMapper, tpmCourseLibraryMapper, rows, operName,
                updateSupport);
    }
}
