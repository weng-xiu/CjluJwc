package com.yu.common.utils.poi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import com.yu.common.annotation.Excel;
import com.yu.common.annotation.Excel.ColumnType;
import com.yu.common.utils.dict.DictUtils;

/**
 * 单元格写入器测试：值类型分支、统计行与下拉/提示校验（含隐藏 sheet 超长下拉）。
 */
class ExcelCellWriterTest
{
    @SuppressWarnings("unused")
    static class CellVo
    {
        @Excel(name = "文本")
        private String text;

        @Excel(name = "备注", defaultValue = "无")
        private String remark;

        @Excel(name = "公式")
        private String formula;

        @Excel(name = "后缀", suffix = "%")
        private String suffixValue;

        @Excel(name = "文本区", cellType = ColumnType.TEXT)
        private String area;

        @Excel(name = "数字", cellType = ColumnType.NUMERIC)
        private Integer num;

        @Excel(name = "小数字符串", cellType = ColumnType.NUMERIC)
        private String decimal;

        @Excel(name = "照片", cellType = ColumnType.IMAGE)
        private String photo;

        @Excel(name = "注：说明")
        private String note;

        @Excel(name = "短下拉", combo = { "A", "B" }, prompt = "只能选 A/B")
        private String shortCombo;

        @Excel(name = "长下拉", combo = { "1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11", "12", "13",
                "14", "15", "16" })
        private String longCombo;

        @Excel(name = "字典下拉", comboReadDict = true, dictType = "sys_yes_no", prompt = "请选择")
        private String dictCombo;
    }

    private static Excel attr(String fieldName) throws Exception
    {
        return CellVo.class.getDeclaredField(fieldName).getAnnotation(Excel.class);
    }

    @Test
    @DisplayName("setCellVo：字符串分支覆盖普通值、公式防注入、空集合、默认值与后缀")
    void setCellVoStringBranches() throws Exception
    {
        try (XSSFWorkbook wb = new XSSFWorkbook())
        {
            Row row = wb.createSheet("s").createRow(0);

            Cell normal = row.createCell(0);
            ExcelCellWriter.setCellVo("abc", attr("text"), normal);
            assertEquals("abc", normal.getStringCellValue());

            Cell formula = row.createCell(1);
            ExcelCellWriter.setCellVo("-1+2", attr("formula"), formula);
            assertEquals("\t-1+2", formula.getStringCellValue(), "公式触发字符需加 tab 前缀防 CSV 注入");

            Cell emptyList = row.createCell(2);
            ExcelCellWriter.setCellVo(List.of(), attr("text"), emptyList);
            assertEquals("", emptyList.getStringCellValue(), "空集合 [] 导出为空串");

            Cell defaultValue = row.createCell(3);
            ExcelCellWriter.setCellVo(null, attr("remark"), defaultValue);
            assertEquals("无", defaultValue.getStringCellValue());

            Cell suffix = row.createCell(4);
            ExcelCellWriter.setCellVo("50", attr("suffixValue"), suffix);
            assertEquals("50%", suffix.getStringCellValue());

            Cell textArea = row.createCell(5);
            ExcelCellWriter.setCellVo("多行", attr("area"), textArea);
            assertEquals("多行", textArea.getStringCellValue());
        }
    }

    @Test
    @DisplayName("setCellVo：数值分支覆盖整数、小数与 null 留空；图片分支无效路径安全跳过")
    void setCellVoNumericAndImageBranches() throws Exception
    {
        try (XSSFWorkbook wb = new XSSFWorkbook())
        {
            Sheet sheet = wb.createSheet("s");
            Row row = sheet.createRow(0);

            Cell intCell = row.createCell(0);
            ExcelCellWriter.setCellVo(5L, attr("num"), intCell);
            assertEquals(5.0d, intCell.getNumericCellValue(), 0.0001d);

            Cell decimalCell = row.createCell(1);
            ExcelCellWriter.setCellVo("1.5", attr("decimal"), decimalCell);
            assertEquals(1.5d, decimalCell.getNumericCellValue(), 0.0001d);

            Cell nullCell = row.createCell(2);
            ExcelCellWriter.setCellVo(null, attr("num"), nullCell);
            assertEquals(CellType.BLANK, nullCell.getCellType(), "空值不写入数值");

            Cell imageCell = row.createCell(3);
            ExcelCellWriter.setCellVo(null, attr("photo"), imageCell);
            ExcelCellWriter.setCellVo("not-exists-file.png", attr("photo"), imageCell);
            assertEquals(CellType.BLANK, imageCell.getCellType());
        }
    }

    @Test
    @DisplayName("addStatisticsRow：非空统计写入合计行并清空，空统计不新增行")
    void addStatisticsRowWritesTotalAndClears() throws Exception
    {
        try (XSSFWorkbook wb = new XSSFWorkbook())
        {
            Sheet sheet = wb.createSheet("s");
            sheet.createRow(0);
            Map<String, CellStyle> styles = new LinkedHashMap<>();
            styles.put("total", wb.createCellStyle());
            Map<Integer, Double> statistics = new LinkedHashMap<>();
            statistics.put(1, 2.5d);
            statistics.put(2, 3.0d);

            ExcelCellWriter.addStatisticsRow(sheet, styles, statistics);

            assertTrue(statistics.isEmpty());
            Row totalRow = sheet.getRow(1);
            assertEquals("合计", totalRow.getCell(0).getStringCellValue());
            assertEquals(2.5d, totalRow.getCell(1).getNumericCellValue(), 0.0001d);
            assertEquals(3.0d, totalRow.getCell(2).getNumericCellValue(), 0.0001d);

            Sheet emptySheet = wb.createSheet("empty");
            ExcelCellWriter.addStatisticsRow(emptySheet, styles, new LinkedHashMap<>());
            assertEquals(-1, emptySheet.getLastRowNum());
        }
    }

    @Test
    @DisplayName("setPromptOrValidation：XSSF 含提示与无提示分支，HSSF 走非 XSSF 分支")
    void setPromptOrValidationBranches() throws Exception
    {
        try (XSSFWorkbook wb = new XSSFWorkbook())
        {
            Sheet sheet = wb.createSheet("s");
            ExcelCellWriter.setPromptOrValidation(sheet, new String[] { "A", "B" }, "请选择", 1, 10, 0, 0);
            assertEquals(1, sheet.getDataValidations().size());
            assertTrue(sheet.getDataValidations().get(0).getShowPromptBox());

            ExcelCellWriter.setPromptOrValidation(sheet, new String[] {}, "", 1, 10, 1, 1);
            assertEquals(2, sheet.getDataValidations().size());
            assertFalse(sheet.getDataValidations().get(1).getShowPromptBox());
        }
        try (HSSFWorkbook wb = new HSSFWorkbook())
        {
            Sheet sheet = wb.createSheet("s");
            ExcelCellWriter.setPromptOrValidation(sheet, new String[] { "A" }, "p", 1, 2, 0, 0);
            assertEquals(1, sheet.getDataValidations().size());
        }
    }

    @Test
    @DisplayName("setDataValidation：列宽、短下拉、超长下拉隐藏 sheet（含复用名称）、字典下拉缓存与非下拉提示列")
    void setDataValidationAllBranches() throws Exception
    {
        try (XSSFWorkbook wb = new XSSFWorkbook())
        {
            Sheet sheet = wb.createSheet("main");
            Row row = sheet.createRow(0);
            ExcelUtil<CellVo> util = new ExcelUtil<>(CellVo.class);
            util.wb = wb;
            util.sheet = sheet;

            // 注：列宽固定 6000，且无提示/下拉不创建校验
            ExcelCellWriter.setDataValidation(util, attr("note"), row, 0);
            assertEquals(6000, sheet.getColumnWidth(0));
            assertEquals(0, sheet.getDataValidations().size());

            // 短下拉：按宽度公式设置列宽并创建显式下拉
            ExcelCellWriter.setDataValidation(util, attr("shortCombo"), row, 1);
            assertEquals((int) ((16d + 0.72) * 256), sheet.getColumnWidth(1));
            assertEquals(1, sheet.getDataValidations().size());

            // 超长下拉（16 项）：创建隐藏 sheet 与名称
            ExcelCellWriter.setDataValidation(util, attr("longCombo"), row, 2);
            assertEquals(2, wb.getNumberOfSheets());
            assertTrue(wb.isSheetHidden(1));
            assertEquals(2, sheet.getDataValidations().size());

            // 字典下拉：首次读取字典并缓存，二次命中缓存
            try (MockedStatic<DictUtils> dict = mockStatic(DictUtils.class))
            {
                dict.when(() -> DictUtils.getDictLabels("sys_yes_no")).thenReturn("是,否");
                ExcelCellWriter.setDataValidation(util, attr("dictCombo"), row, 4);
                ExcelCellWriter.setDataValidation(util, attr("dictCombo"), row, 5);
                dict.verify(() -> DictUtils.getDictLabels(anyString()), times(1));
            }
            assertEquals(4, sheet.getDataValidations().size());
        }
    }
}
