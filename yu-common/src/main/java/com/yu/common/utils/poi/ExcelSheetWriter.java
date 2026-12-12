package com.yu.common.utils.poi;

import java.lang.reflect.Field;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.yu.common.annotation.Excel;
import com.yu.common.annotation.Excel.Type;

/**
 * Excel 导出工作表写入器（A-9：从 {@link ExcelUtil} 拆出的导出流程）。
 *
 * <p>负责表头行与数据行的落表顺序、子列表展开与合并区域，单元格内容/样式仍由
 * {@link ExcelUtil#addCell} 与 {@link ExcelUtil#createHeadCell} 处理。</p>
 *
 * @author yu
 */
final class ExcelSheetWriter
{
    private static final Logger log = LoggerFactory.getLogger(ExcelSheetWriter.class);

    private ExcelSheetWriter()
    {
    }

    /**
     * 按每页 {@link ExcelUtil#sheetSize} 行写入所有 sheet。
     *
     * @param util 导出实例
     * @param <T> 实体类型
     */
    static <T> void writeSheet(ExcelUtil<T> util)
    {
        // 取出一共有多少个sheet.
        int sheetNo = Math.max(1, (int) Math.ceil(util.exportList().size() * 1.0 / ExcelUtil.sheetSize));
        for (int index = 0; index < sheetNo; index++)
        {
            util.createSheet(sheetNo, index);

            // 产生一行
            Sheet sheet = util.exportSheet();
            Row row = sheet.createRow(util.exportRownum());
            int column = 0;
            // 写入各个字段的列头名称
            for (Object[] os : util.exportFields())
            {
                Field field = (Field) os[0];
                Excel excel = (Excel) os[1];
                if (Collection.class.isAssignableFrom(field.getType()))
                {
                    List<Field> currentSubFields = util.exportSubFieldsMap().get(field.getName());
                    for (Field subField : currentSubFields)
                    {
                        Excel subExcel = subField.getAnnotation(Excel.class);
                        util.createHeadCell(subExcel, row, column++);
                    }
                }
                else
                {
                    util.createHeadCell(excel, row, column++);
                }
            }
            if (Type.EXPORT.equals(util.exportType()))
            {
                fillExcelData(util, index);
                util.addStatisticsRow();
            }
        }
    }

    /**
     * 填充一个 sheet 的数据行。
     *
     * @param util 导出实例
     * @param index sheet 序号
     * @param <T> 实体类型
     */
    @SuppressWarnings("unchecked")
    static <T> void fillExcelData(ExcelUtil<T> util, int index)
    {
        int startNo = index * ExcelUtil.sheetSize;
        List<T> list = util.exportList();
        int endNo = Math.min(startNo + ExcelUtil.sheetSize, list.size());
        int currentRowNum = util.exportRownum() + 1; // 从标题行后开始
        Sheet sheet = util.exportSheet();

        for (int i = startNo; i < endNo; i++)
        {
            Row row = sheet.createRow(currentRowNum);
            T vo = list.get(i);
            int column = 0;
            int maxSubListSize = getCurrentMaxSubListSize(util, vo);
            for (Object[] os : util.exportFields())
            {
                Field field = (Field) os[0];
                Excel excel = (Excel) os[1];
                if (Collection.class.isAssignableFrom(field.getType()))
                {
                    try
                    {
                        Collection<?> subList = (Collection<?>) util.exportTargetValue(vo, field, excel);
                        List<Field> currentSubFields = util.exportSubFieldsMap().get(field.getName());
                        if (subList != null && !subList.isEmpty())
                        {
                            int subIndex = 0;
                            for (Object subVo : subList)
                            {
                                Row subRow = sheet.getRow(currentRowNum + subIndex);
                                if (subRow == null)
                                {
                                    subRow = sheet.createRow(currentRowNum + subIndex);
                                }

                                int subColumn = column;
                                for (Field subField : currentSubFields)
                                {
                                    Excel subExcel = subField.getAnnotation(Excel.class);
                                    util.addCell(subExcel, subRow, (T) subVo, subField, subColumn++);
                                }
                                subIndex++;
                            }
                        }
                        column += currentSubFields.size();
                    }
                    catch (Exception e)
                    {
                        log.error("填充集合数据失败", e);
                    }
                }
                else
                {
                    // 创建单元格并设置值
                    util.addCell(excel, row, vo, field, column);
                    if (maxSubListSize > 1 && excel.needMerge())
                    {
                        sheet.addMergedRegion(new CellRangeAddress(currentRowNum, currentRowNum + maxSubListSize - 1,
                                column, column));
                    }
                    column++;
                }
            }
            currentRowNum += maxSubListSize;
        }
    }

    /**
     * 获取子列表最大数
     */
    private static <T> int getCurrentMaxSubListSize(ExcelUtil<T> util, T vo)
    {
        int maxSubListSize = 1;
        for (Object[] os : util.exportFields())
        {
            Field field = (Field) os[0];
            if (Collection.class.isAssignableFrom(field.getType()))
            {
                try
                {
                    Collection<?> subList = (Collection<?>) util.exportTargetValue(vo, field, (Excel) os[1]);
                    if (subList != null && !subList.isEmpty())
                    {
                        maxSubListSize = Math.max(maxSubListSize, subList.size());
                    }
                }
                catch (Exception e)
                {
                    log.error("获取集合大小失败", e);
                }
            }
        }
        return maxSubListSize;
    }
}
