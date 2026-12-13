package com.yu.common.utils.poi;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;

import com.yu.common.annotation.Excel;
import com.yu.common.annotation.Excel.Type;
import com.yu.common.utils.text.StringUtils;

/**
 * Excel 导出生命周期支持（A-9：从 {@link ExcelUtil} 拆出的初始化/标题/分页逻辑）。
 *
 * <p>只访问 {@link ExcelUtil} 的包内导出状态，不改变对外 API。</p>
 *
 * @author yu
 */
final class ExcelExportSupport
{
    private ExcelExportSupport()
    {
    }

    static <T> void init(ExcelUtil<T> util, List<T> list, String sheetName, String title, Type type)
    {
        if (list == null)
        {
            list = new ArrayList<T>();
        }
        util.list = list;
        util.sheetName = sheetName;
        util.type = type;
        util.title = title;
        util.createExcelField();
        createWorkbook(util);
        createTitle(util);
        createSubHead(util);
    }

    /**
     * 创建excel第一行标题
     */
    static <T> void createTitle(ExcelUtil<T> util)
    {
        if (StringUtils.isNotEmpty(util.title))
        {
            int titleLastCol = util.fields.size() - 1;
            if (util.isSubList())
            {
                for (List<Field> currentSubFields : util.subFieldsMap.values())
                {
                    titleLastCol = titleLastCol + currentSubFields.size() - 1;
                }
            }
            Row titleRow = util.sheet.createRow(util.rownum == 0 ? util.rownum++ : 0);
            titleRow.setHeightInPoints(30);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellStyle(util.styles.get("title"));
            titleCell.setCellValue(util.title);
            util.sheet.addMergedRegion(
                    new CellRangeAddress(titleRow.getRowNum(), titleRow.getRowNum(), 0, titleLastCol));
        }
    }

    /**
     * 创建对象的子列表名称
     */
    static <T> void createSubHead(ExcelUtil<T> util)
    {
        if (util.isSubList())
        {
            Row subRow = util.sheet.createRow(util.rownum);
            int column = 0;
            for (Object[] objects : util.fields)
            {
                Field field = (Field) objects[0];
                Excel attr = (Excel) objects[1];
                CellStyle cellStyle = util.styles.get(
                        StringUtils.format("header_{}_{}", attr.headerColor(), attr.headerBackgroundColor()));
                if (Collection.class.isAssignableFrom(field.getType()))
                {
                    Cell cell = subRow.createCell(column);
                    cell.setCellValue(attr.name());
                    cell.setCellStyle(cellStyle);
                    int subFieldSize = util.subFieldsMap != null ? util.subFieldsMap.get(field.getName()).size() : 0;
                    if (subFieldSize > 1)
                    {
                        CellRangeAddress cellAddress = new CellRangeAddress(util.rownum, util.rownum, column,
                                column + subFieldSize - 1);
                        util.sheet.addMergedRegion(cellAddress);
                    }
                    column += subFieldSize;
                }
                else
                {
                    Cell cell = subRow.createCell(column++);
                    cell.setCellValue(attr.name());
                    cell.setCellStyle(cellStyle);
                }
            }
            util.rownum++;
        }
    }

    /**
     * 创建一个工作簿
     */
    static <T> void createWorkbook(ExcelUtil<T> util)
    {
        util.wb = new SXSSFWorkbook(500);
        util.sheet = util.wb.createSheet();
        util.wb.setSheetName(0, util.sheetName);
        util.styles = ExcelStyleUtils.createStyles(util.wb, util.fields);
    }

    /**
     * 创建工作表
     *
     * @param sheetNo sheet数量
     * @param index 序号
     */
    static <T> void createSheet(ExcelUtil<T> util, int sheetNo, int index)
    {
        // 设置工作表的名称.
        if (sheetNo > 1 && index > 0)
        {
            util.sheet = util.wb.createSheet();
            createTitle(util);
            int actualIndex = util.wb.getSheetIndex(util.sheet);
            util.wb.setSheetName(actualIndex, util.sheetName + index);
        }
    }

    /**
     * 初始化已有工作簿（多 Sheet 导出专用）。
     */
    static <T> void initWithWorkbook(ExcelUtil<T> util, SXSSFWorkbook wb, List<T> list, String sheetName,
            String title)
    {
        if (list == null)
        {
            list = new ArrayList<T>();
        }
        util.list = list;
        util.sheetName = sheetName;
        util.title = title != null ? title : "";
        util.type = Type.EXPORT;
        util.rownum = 0;
        util.wb = wb;
        util.sheet = wb.createSheet(sheetName);
        util.createExcelField();
        util.styles = ExcelStyleUtils.createStyles(wb, util.fields);
        createTitle(util);
        createSubHead(util);
    }
}
