package com.yu.common.utils.poi;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.commons.lang3.RegExUtils;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.ClientAnchor;
import org.apache.poi.ss.usermodel.DataValidation;
import org.apache.poi.ss.usermodel.DataValidationConstraint;
import org.apache.poi.ss.usermodel.DataValidationHelper;
import org.apache.poi.ss.usermodel.Name;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.xssf.usermodel.XSSFClientAnchor;
import org.apache.poi.xssf.usermodel.XSSFDataValidation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.yu.common.annotation.Excel;
import com.yu.common.annotation.Excel.ColumnType;
import com.yu.common.core.text.Convert;
import com.yu.common.utils.dict.DictUtils;
import com.yu.common.utils.text.StringUtils;
import com.yu.common.utils.file.ImageUtils;

/**
 * Excel 单元格写入器（A-9：从 {@link ExcelUtil} 拆出的单元格级导出逻辑）。
 *
 * <p>负责表头/数据单元格、图片列、下拉校验与合计行；工作表状态通过 {@link ExcelUtil}
 * 的包内访问器读取，避免把单元格细节与导入/字段发现混在同一个类。</p>
 *
 * @author yu
 */
final class ExcelCellWriter
{
    private static final Logger log = LoggerFactory.getLogger(ExcelCellWriter.class);

    private ExcelCellWriter()
    {
    }

    /**
     * 创建表头单元格。
     */
    static Cell createHeadCell(ExcelUtil<?> util, Excel attr, Row row, int column)
    {
        Cell cell = row.createCell(column);
        cell.setCellValue(attr.name());
        setDataValidation(util, attr, row, column);
        cell.setCellStyle(util.exportStyles().get(
                StringUtils.format("header_{}_{}", attr.headerColor(), attr.headerBackgroundColor())));
        if (util.isSubList())
        {
            // 填充默认样式，防止合并单元格样式失效
            util.exportSheet().setDefaultColumnStyle(column, util.exportStyles().get(
                    StringUtils.format("data_{}_{}_{}_{}_{}", attr.align(), attr.color(), attr.backgroundColor(),
                            attr.cellType(), attr.wrapText())));
            if (attr.needMerge())
            {
                util.exportSheet().addMergedRegion(
                        new CellRangeAddress(util.exportRownum() - 1, util.exportRownum(), column, column));
            }
        }
        return cell;
    }

    /**
     * 设置单元格信息。
     */
    static void setCellVo(Object value, Excel attr, Cell cell)
    {
        if (ColumnType.STRING == attr.cellType() || ColumnType.TEXT == attr.cellType())
        {
            String cellValue = Convert.toStr(value);
            // 对于任何以表达式触发字符 =-+@开头的单元格，直接使用tab字符作为前缀，防止CSV注入。
            if (StringUtils.startsWithAny(cellValue, ExcelUtil.FORMULA_STR))
            {
                cellValue = RegExUtils.replaceFirst(cellValue, ExcelUtil.FORMULA_REGEX_STR, "\t$0");
            }
            if (value instanceof Collection && StringUtils.equals("[]", cellValue))
            {
                cellValue = StringUtils.EMPTY;
            }
            cell.setCellValue(StringUtils.isNull(cellValue) ? attr.defaultValue() : cellValue + attr.suffix());
        }
        else if (ColumnType.NUMERIC == attr.cellType())
        {
            if (StringUtils.isNotNull(value))
            {
                cell.setCellValue(StringUtils.contains(Convert.toStr(value), ".") ? Convert.toDouble(value)
                        : Convert.toInt(value));
            }
        }
        else if (ColumnType.IMAGE == attr.cellType())
        {
            ClientAnchor anchor = new XSSFClientAnchor(0, 0, 0, 0, (short) cell.getColumnIndex(),
                    cell.getRow().getRowNum(), (short) (cell.getColumnIndex() + 1), cell.getRow().getRowNum() + 1);
            String propertyValue = Convert.toStr(value);
            if (StringUtils.isNotEmpty(propertyValue))
            {
                List<String> imagePaths = StringUtils.str2List(propertyValue, ExcelUtil.SEPARATOR);
                for (String imagePath : imagePaths)
                {
                    byte[] data = ImageUtils.getImage(imagePath);
                    if (data == null)
                    {
                        // 附件被移走或路径失效时留空，不能因为一张图让整张表导不出去
                        continue;
                    }
                    ExcelPictureUtils.getDrawingPatriarch(cell.getSheet()).createPicture(anchor,
                            cell.getSheet().getWorkbook().addPicture(data, ExcelCellUtils.getImageType(data)));
                }
            }
        }
    }

    /**
     * 设置列宽与下拉/提示校验。
     */
    static void setDataValidation(ExcelUtil<?> util, Excel attr, Row row, int column)
    {
        Sheet sheet = util.exportSheet();
        if (attr.name().indexOf("注：") >= 0)
        {
            sheet.setColumnWidth(column, 6000);
        }
        else
        {
            // 设置列宽
            sheet.setColumnWidth(column, (int) ((attr.width() + 0.72) * 256));
        }
        if (StringUtils.isNotEmpty(attr.prompt()) || attr.combo().length > 0 || attr.comboReadDict())
        {
            String[] comboArray = attr.combo();
            if (attr.comboReadDict())
            {
                if (!util.sysDictMap.containsKey("combo_" + attr.dictType()))
                {
                    String labels = DictUtils.getDictLabels(attr.dictType());
                    util.sysDictMap.put("combo_" + attr.dictType(), labels);
                }
                String val = util.sysDictMap.get("combo_" + attr.dictType());
                comboArray = StringUtils.split(val, DictUtils.SEPARATOR);
            }
            if (comboArray.length > 15 || StringUtils.join(comboArray).length() > 255)
            {
                // 如果下拉数大于15或字符串长度大于255，则使用一个新sheet存储，避免生成的模板下拉值获取不到
                setXSSFValidationWithHidden(util.exportWorkbook(), sheet, comboArray, attr.prompt(), 1, 100, column,
                        column);
            }
            else
            {
                // 提示信息或只能选择不能输入的列内容.
                setPromptOrValidation(sheet, comboArray, attr.prompt(), 1, 100, column, column);
            }
        }
    }

    /**
     * 添加数据单元格。
     */
    @SuppressWarnings("deprecation")
    static <T> Cell addCell(ExcelUtil<T> util, Excel attr, Row row, T vo, Field field, int column)
    {
        Cell cell = null;
        try
        {
            // 设置行高
            row.setHeight(util.exportMaxHeight());
            // 根据Excel中设置情况决定是否导出,有些情况需要保持为空,希望用户填写这一列.
            if (attr.isExport())
            {
                // 创建cell
                cell = row.createCell(column);
                if (util.isSubListValue(vo) && util.getListCellValue(vo) > 1 && attr.needMerge())
                {
                    if (util.exportSubMergedLastRowNum() >= util.exportSubMergedFirstRowNum())
                    {
                        util.exportSheet().addMergedRegion(new CellRangeAddress(util.exportSubMergedFirstRowNum(),
                                util.exportSubMergedLastRowNum(), column, column));
                    }
                }
                cell.setCellStyle(util.exportStyles().get(
                        StringUtils.format("data_{}_{}_{}_{}_{}", attr.align(), attr.color(), attr.backgroundColor(),
                                attr.cellType(), attr.wrapText())));

                // 用于读取对象中的属性
                Object value = util.exportTargetValue(vo, field, attr);
                String dateFormat = attr.dateFormat();
                String readConverterExp = attr.readConverterExp();
                String separator = attr.separator();
                String dictType = attr.dictType();
                if (StringUtils.isNotEmpty(dateFormat) && StringUtils.isNotNull(value))
                {
                    cell.setCellStyle(util.createCellStyleInternal(cell.getCellStyle(), dateFormat));
                    cell.setCellValue(ExcelCellUtils.parseDateToStr(dateFormat, value));
                }
                else if (StringUtils.isNotEmpty(readConverterExp) && StringUtils.isNotNull(value))
                {
                    cell.setCellValue(
                            ExcelExpressionUtils.convertByExp(Convert.toStr(value), readConverterExp, separator));
                }
                else if (StringUtils.isNotEmpty(dictType) && StringUtils.isNotNull(value))
                {
                    if (!util.sysDictMap.containsKey(dictType + value))
                    {
                        String lable = ExcelExpressionUtils.convertDictByExp(Convert.toStr(value), dictType,
                                separator);
                        util.sysDictMap.put(dictType + value, lable);
                    }
                    cell.setCellValue(util.sysDictMap.get(dictType + value));
                }
                else if (value instanceof BigDecimal && -1 != attr.scale())
                {
                    cell.setCellValue((((BigDecimal) value).setScale(attr.scale(), attr.roundingMode())).doubleValue());
                }
                else if (!attr.handler().equals(ExcelHandlerAdapter.class))
                {
                    cell.setCellValue(util.dataFormatHandlerAdapter(value, attr, cell));
                }
                else
                {
                    // 设置列类型
                    setCellVo(value, attr, cell);
                }
                addStatisticsData(util.exportStatistics(), column, Convert.toStr(value), attr);
            }
        }
        catch (Exception e)
        {
            log.error("导出Excel失败{}", e);
        }
        return cell;
    }

    /**
     * 合计统计信息。
     */
    private static void addStatisticsData(Map<Integer, Double> statistics, Integer index, String text, Excel entity)
    {
        if (entity != null && entity.isStatistics())
        {
            Double temp = 0D;
            if (!statistics.containsKey(index))
            {
                statistics.put(index, temp);
            }
            try
            {
                temp = Double.valueOf(text);
            }
            catch (NumberFormatException e)
            {
                // empty-catch-ok: 统计列遇到非数字单元格时该行不计入求和，不能让整张导出失败
            }
            statistics.put(index, statistics.get(index) + temp);
        }
    }

    /**
     * 创建统计行。
     */
    static void addStatisticsRow(Sheet sheet, Map<String, CellStyle> styles, Map<Integer, Double> statistics)
    {
        if (statistics.size() > 0)
        {
            Row row = sheet.createRow(sheet.getLastRowNum() + 1);
            Set<Integer> keys = statistics.keySet();
            Cell cell = row.createCell(0);
            cell.setCellStyle(styles.get("total"));
            cell.setCellValue("合计");

            for (Integer key : keys)
            {
                cell = row.createCell(key);
                cell.setCellStyle(styles.get("total"));
                cell.setCellValue(statistics.get(key));
            }
            statistics.clear();
        }
    }

    /**
     * 设置 POI XSSFSheet 单元格提示或选择框。
     */
    static void setPromptOrValidation(Sheet sheet, String[] textlist, String promptContent, int firstRow, int endRow,
            int firstCol, int endCol)
    {
        DataValidationHelper helper = sheet.getDataValidationHelper();
        DataValidationConstraint constraint = textlist.length > 0 ? helper.createExplicitListConstraint(textlist)
                : helper.createCustomConstraint("DD1");
        CellRangeAddressList regions = new CellRangeAddressList(firstRow, endRow, firstCol, endCol);
        DataValidation dataValidation = helper.createValidation(constraint, regions);
        if (StringUtils.isNotEmpty(promptContent))
        {
            // 如果设置了提示信息则鼠标放上去提示
            dataValidation.createPromptBox("", promptContent);
            dataValidation.setShowPromptBox(true);
        }
        // 处理Excel兼容性问题
        if (dataValidation instanceof XSSFDataValidation)
        {
            dataValidation.setSuppressDropDownArrow(true);
            dataValidation.setShowErrorBox(true);
        }
        else
        {
            dataValidation.setSuppressDropDownArrow(false);
        }
        sheet.addValidationData(dataValidation);
    }

    /**
     * 设置某些列的值只能输入预制的数据,显示下拉框（兼容超出一定数量的下拉框）。
     */
    static void setXSSFValidationWithHidden(Workbook wb, Sheet sheet, String[] textlist, String promptContent,
            int firstRow, int endRow, int firstCol, int endCol)
    {
        String hideSheetName = "combo_" + firstCol + "_" + endCol;
        Sheet hideSheet = null;
        String hideSheetDataName = hideSheetName + "_data";
        Name name = wb.getName(hideSheetDataName);
        if (name != null)
        {
            // 名称已存在，尝试从名称的引用中找到sheet名称
            String refersToFormula = name.getRefersToFormula();
            if (StringUtils.isNotEmpty(refersToFormula) && refersToFormula.contains("!"))
            {
                String sheetNameFromFormula = refersToFormula.substring(0, refersToFormula.indexOf("!"));
                hideSheet = wb.getSheet(sheetNameFromFormula);
            }
        }

        if (hideSheet == null)
        {
            hideSheet = wb.createSheet(hideSheetName); // 用于存储 下拉菜单数据
            for (int i = 0; i < textlist.length; i++)
            {
                hideSheet.createRow(i).createCell(0).setCellValue(textlist[i]);
            }
            // 创建名称，可被其他单元格引用
            name = wb.createName();
            name.setNameName(hideSheetDataName);
            name.setRefersToFormula(hideSheetName + "!$A$1:$A$" + textlist.length);
        }

        DataValidationHelper helper = sheet.getDataValidationHelper();
        // 加载下拉列表内容
        DataValidationConstraint constraint = helper.createFormulaListConstraint(hideSheetDataName);
        // 设置数据有效性加载在哪个单元格上,四个参数分别是：起始行、终止行、起始列、终止列
        CellRangeAddressList regions = new CellRangeAddressList(firstRow, endRow, firstCol, endCol);
        // 数据有效性对象
        DataValidation dataValidation = helper.createValidation(constraint, regions);
        if (StringUtils.isNotEmpty(promptContent))
        {
            // 如果设置了提示信息则鼠标放上去提示
            dataValidation.createPromptBox("", promptContent);
            dataValidation.setShowPromptBox(true);
        }
        // 处理Excel兼容性问题
        if (dataValidation instanceof XSSFDataValidation)
        {
            dataValidation.setSuppressDropDownArrow(true);
            dataValidation.setShowErrorBox(true);
        }
        else
        {
            dataValidation.setSuppressDropDownArrow(false);
        }

        sheet.addValidationData(dataValidation);
        // 设置hiddenSheet隐藏
        wb.setSheetHidden(wb.getSheetIndex(hideSheet), true);
    }
}
