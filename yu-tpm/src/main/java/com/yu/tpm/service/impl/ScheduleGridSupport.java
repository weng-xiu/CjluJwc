package com.yu.tpm.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.yu.tpm.domain.dto.AutoScheduleItem;
import com.yu.tpm.domain.dto.SchedulableClassroom;
import com.yu.tpm.domain.dto.ScheduleCandidate;

/**
 * 时间片排课网格与软约束评分（A-9：从 {@link ScheduleOptimizationServiceImpl} 拆出）。
 *
 * @author yu
 */
final class ScheduleGridSupport
{
    private ScheduleGridSupport()
    {
    }

    /** 数值裁剪到 [min,max] */
    static int clamp(int v, int min, int max)
    {
        if (v < min) { return min; }
        if (v > max) { return max; }
        return v;
    }

    /** 新建 [days+1][ppd+1] 占用网格（1 基索引） */
    static boolean[][] newGrid(int days, int ppd)
    {
        return new boolean[days + 1][ppd + 1];
    }

    /** 标记节次区间占用 */
    static void markOccupied(boolean[][] grid, int day, int start, int end)
    {
        for (int p = start; p <= end; p++)
        {
            if (day >= 0 && day < grid.length && p >= 1 && p < grid[day].length)
            {
                grid[day][p] = true;
            }
        }
    }

    /** 判断节次区间是否空闲（grid 为 null 视为空闲） */
    static boolean blockFree(boolean[][] grid, int day, int start, int end)
    {
        if (grid == null) { return true; }
        for (int p = start; p <= end; p++)
        {
            if (day >= 0 && day < grid.length && p >= 1 && p < grid[day].length && grid[day][p])
            {
                return false;
            }
        }
        return true;
    }

    /** 由总学时与周数推导周课时；无学时数据取默认周课时 */
    static int deriveWeeklyHours(ScheduleCandidate c, int weeks, int defaultWeeklyHours)
    {
        int wh;
        if (c.getTotalHours() != null && c.getTotalHours() > 0 && weeks > 0)
        {
            wh = (int) Math.round(c.getTotalHours() / (double) weeks);
        }
        else
        {
            wh = defaultWeeklyHours;
        }
        return wh < 1 ? 1 : wh;
    }

    /** 由周课时推导每周会话数（每会话 pps 节），并裁剪到 [1,days] */
    static int computeSessions(int weeklyHours, int pps, int days)
    {
        int sessions = (int) Math.ceil(weeklyHours / (double) pps);
        if (sessions < 1) { sessions = 1; }
        if (sessions > days) { sessions = days; }
        return sessions;
    }

    /** 择日顺序：优先未用过的天（不连堂/铺开），再按教师当日负载升序、日期升序（周课时均衡） */
    static List<Integer> orderDays(int days, Set<Integer> usedDays, Long teacherId,
            Map<Long, int[]> teacherDayLoad)
    {
        List<Integer> order = new ArrayList<>();
        for (int d = 1; d <= days; d++) { order.add(d); }
        final int[] load = teacherId != null ? teacherDayLoad.get(teacherId) : null;
        order.sort((a, b) -> {
            int ua = usedDays.contains(a) ? 1 : 0;
            int ub = usedDays.contains(b) ? 1 : 0;
            if (ua != ub) { return ua - ub; }
            int la = load != null ? load[a] : 0;
            int lb = load != null ? load[b] : 0;
            if (la != lb) { return la - lb; }
            return a - b;
        });
        return order;
    }

    /** 在满足容量且时段空闲的教室中按软约束评分择优（类型匹配 > 同校区 > 同楼宇 > 容量贴合） */
    static SchedulableClassroom chooseClassroom(List<SchedulableClassroom> rooms, Map<Long, boolean[][]> roomGrid,
            int day, int start, int end, int reqCap, boolean needsLab, Long campusId, Long primaryBuilding)
    {
        SchedulableClassroom best = null;
        int bestScore = Integer.MIN_VALUE;
        for (SchedulableClassroom r : rooms)
        {
            if (r.getCapacity() == null || r.getCapacity() < reqCap) { continue; }
            if (!blockFree(roomGrid.get(r.getClassroomId()), day, start, end)) { continue; }
            boolean lab = isLabRoom(r.getTypeName());
            int score;
            if (needsLab) { score = lab ? 100 : -20; }
            else { score = lab ? -10 : 5; }
            if (campusId != null && campusId.equals(r.getCampusId())) { score += 50; }
            if (primaryBuilding != null && primaryBuilding.equals(r.getBuildingId())) { score += 30; }
            score -= (r.getCapacity() - reqCap) / 10;
            if (score > bestScore)
            {
                bestScore = score;
                best = r;
            }
        }
        return best;
    }

    /** 依据教室类型名称判断是否实验/机房类 */
    static boolean isLabRoom(String typeName)
    {
        if (typeName == null) { return false; }
        return typeName.contains("实验") || typeName.contains("机房") || typeName.contains("实践")
                || typeName.contains("实训") || typeName.contains("计算");
    }

    static SchedulableClassroom findRoomById(List<SchedulableClassroom> rooms, Long id)
    {
        if (id == null) { return null; }
        for (SchedulableClassroom r : rooms)
        {
            if (id.equals(r.getClassroomId())) { return r; }
        }
        return null;
    }

    static String buildNote(boolean needsLab, SchedulableClassroom room, Long campusId, Long primaryBuilding,
            int reqCap)
    {
        StringBuilder sb = new StringBuilder();
        if (needsLab && isLabRoom(room.getTypeName())) { sb.append("实验/机房匹配; "); }
        if (campusId != null && campusId.equals(room.getCampusId())) { sb.append("同校区; "); }
        if (primaryBuilding != null && primaryBuilding.equals(room.getBuildingId())) { sb.append("同楼宇; "); }
        sb.append("容量").append(room.getCapacity()).append("≥").append(reqCap);
        return sb.toString();
    }

    /** 方案对象安全取整 */
    static int toInt(Object v)
    {
        if (v instanceof Number) { return ((Number) v).intValue(); }
        return 0;
    }

    /** 统计某方案试排明细中软约束命中数（实验/机房匹配 +3，同校区 +2，同楼宇 +1） */
    @SuppressWarnings("unchecked")
    static int countSoftHits(Object itemsObj)
    {
        int hit = 0;
        if (!(itemsObj instanceof List)) { return hit; }
        for (Object o : (List<Object>) itemsObj)
        {
            if (!(o instanceof AutoScheduleItem)) { continue; }
            String note = ((AutoScheduleItem) o).getNote();
            if (note == null) { continue; }
            if (note.contains("实验/机房匹配")) { hit += 3; }
            if (note.contains("同校区")) { hit += 2; }
            if (note.contains("同楼宇")) { hit += 1; }
        }
        return hit;
    }
}
