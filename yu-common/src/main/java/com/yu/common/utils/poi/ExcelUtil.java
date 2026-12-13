package com.yu.common.utils.poi;

import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.util.IOUtils;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.yu.common.annotation.Excel;
import com.yu.common.annotation.Excel.Type;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.exception.UtilException;
import com.yu.common.utils.text.StringUtils;

/**
 * Excel相关处理
 * 
 * @author ruoyi
 */
public class ExcelUtil<T>
{
    private static final Logger log = LoggerFactory.getLogger(ExcelUtil.class);

    public static final String SEPARATOR = ",";

    public static final String FORMULA_REGEX_STR = "=|-|\\+|@";

    public static final String[] FORMULA_STR = { "=", "-", "+", "@" };

    /**
     * 用于dictType属性数据存储，避免重复查缓存
     */
    public Map<String, String> sysDictMap = new HashMap<String, String>();

    /**
     * 单元格样式缓存
     */
    private Map<String, CellStyle> cellStyleCache = new HashMap<String, CellStyle>();

    /**
     * Excel sheet最大行数，默认65536
     */
    public static final int sheetSize = 65536;

    /**
     * 工作表名称
     */
    String sheetName;

    /**
     * 导出类型（EXPORT:导出数据；IMPORT：导入模板）
     */
    Type type;

    /**
     * 工作薄对象
     */
    Workbook wb;

    /**
     * 工作表对象
     */
    Sheet sheet;

    /**
     * 样式列表
     */
    Map<String, CellStyle> styles;

    /**
     * 导入导出数据列表
     */
    List<T> list;

    /**
     * 注解列表
     */
    List<Object[]> fields;

    /**
     * 当前行号
     */
    int rownum;

    /**
     * 标题
     */
    String title;

    /**
     * 最大高度
     */
    short maxHeight;

    /**
     * 合并后最后行数
     */
    private int subMergedLastRowNum = 0;

    /**
     * 合并后开始行数
     */
    private int subMergedFirstRowNum = 1;

    /**
     * 对象的子列表方法
     */
    private Map<String, Method> subMethods;

    /**
     * 对象的子列表属性
     */
    Map<String, List<Field>> subFieldsMap;

    /**
     * 统计列表
     */
    private Map<Integer, Double> statistics = new HashMap<Integer, Double>();

    /**
     * 实体对象
     */
    public Class<T> clazz;

    /**
     * 需要显示列属性
     */
    public String[] includeFields;

    /**
     * 需要排除列属性
     */
    public String[] excludeFields;

    /** 以下包内访问器供 {@link ExcelSheetWriter} 读取导出状态，避免把写入流程与实例字段耦合在同一文件。 */
    List<T> exportList()
    {
        return list;
    }

    List<Object[]> exportFields()
    {
        return fields;
    }

    Map<String, List<Field>> exportSubFieldsMap()
    {
        return subFieldsMap;
    }

    Type exportType()
    {
        return type;
    }

    Sheet exportSheet()
    {
        return sheet;
    }

    int exportRownum()
    {
        return rownum;
    }

    Object exportTargetValue(T vo, Field field, Excel excel) throws Exception
    {
        return ExcelValueUtils.getTargetValue(vo, field, excel);
    }

    Workbook exportWorkbook()
    {
        return wb;
    }

    Map<String, CellStyle> exportStyles()
    {
        return styles;
    }

    short exportMaxHeight()
    {
        return maxHeight;
    }

    int exportSubMergedFirstRowNum()
    {
        return subMergedFirstRowNum;
    }

    int exportSubMergedLastRowNum()
    {
        return subMergedLastRowNum;
    }

    Map<Integer, Double> exportStatistics()
    {
        return statistics;
    }

    CellStyle createCellStyleInternal(CellStyle cellStyle, String format)
    {
        return createCellStyle(cellStyle, format);
    }

    public ExcelUtil(Class<T> clazz)
    {
        this.clazz = clazz;
    }

    /**
     * 仅在Excel中显示列属性
     *
     * @param fields 列属性名 示例[单个"name"/多个"id","name"]
     */
    public void showColumn(String... fields)
    {
        this.includeFields = fields;
    }

    /**
     * 隐藏Excel中列属性
     *
     * @param fields 列属性名 示例[单个"name"/多个"id","name"]
     */
    public void hideColumn(String... fields)
    {
        this.excludeFields = fields;
    }

    void init(List<T> list, String sheetName, String title, Type type)
    {
        ExcelExportSupport.init(this, list, sheetName, title, type);
    }

    /**
     * 对excel表单默认第一个索引名转换成list
     * 
     * @param is 输入流
     * @return 转换后集合
     */
    public List<T> importExcel(InputStream is)
    {
        return importExcel(is, 0);
    }

    /**
     * 对excel表单默认第一个索引名转换成list
     * 
     * @param is 输入流
     * @param titleNum 标题占用行数
     * @return 转换后集合
     */
    public List<T> importExcel(InputStream is, int titleNum)
    {
        List<T> list = null;
        try
        {
            list = importExcel(StringUtils.EMPTY, is, titleNum);
        }
        catch (Exception e)
        {
            log.error("导入Excel异常{}", e.getMessage());
            throw new UtilException(e.getMessage());
        }
        finally
        {
            IOUtils.closeQuietly(is);
        }
        return list;
    }

    /**
     * 对excel表单指定表格索引名转换成list
     * 
     * @param sheetName 表格索引名
     * @param titleNum 标题占用行数
     * @param is 输入流
     * @return 转换后集合
     */
    public List<T> importExcel(String sheetName, InputStream is, int titleNum) throws Exception
    {
        this.type = Type.IMPORT;
        return ExcelImportHelper.importExcel(clazz, this.getFields(), sysDictMap, sheetName, is, titleNum);
    }

    /**
     * 对list数据源将其里面的数据导入到excel表单
     * 
     * @param list 导出数据集合
     * @param sheetName 工作表的名称
     * @return 结果
     */
    public AjaxResult exportExcel(List<T> list, String sheetName)
    {
        return exportExcel(list, sheetName, StringUtils.EMPTY);
    }

    /**
     * 对list数据源将其里面的数据导入到excel表单
     * 
     * @param list 导出数据集合
     * @param sheetName 工作表的名称
     * @param title 标题
     * @return 结果
     */
    public AjaxResult exportExcel(List<T> list, String sheetName, String title)
    {
        this.init(list, sheetName, title, Type.EXPORT);
        return exportExcel();
    }

    /**
     * 对list数据源将其里面的数据导入到excel表单
     * 
     * @param response 返回数据
     * @param list 导出数据集合
     * @param sheetName 工作表的名称
     * @return 结果
     */
    public void exportExcel(HttpServletResponse response, List<T> list, String sheetName)
    {
        exportExcel(response, list, sheetName, StringUtils.EMPTY);
    }

    /**
     * 对list数据源将其里面的数据导入到excel表单
     * 
     * @param response 返回数据
     * @param list 导出数据集合
     * @param sheetName 工作表的名称
     * @param title 标题
     * @return 结果
     */
    public void exportExcel(HttpServletResponse response, List<T> list, String sheetName, String title)
    {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        this.init(list, sheetName, title, Type.EXPORT);
        exportExcel(response);
    }

    /**
     * 导出为内存字节，供异步任务持久化与跨实例下载。
     *
     * <p>与 {@link #exportExcel(HttpServletResponse)} 不同，这里不吞写盘异常；
     * 生成失败必须让异步任务进入失败终态，不能留下空文件或伪装成功。</p>
     *
     * @param list 导出数据集合
     * @param sheetName 工作表名称
     * @return xlsx 字节
     */
    public byte[] exportExcelBytes(List<T> list, String sheetName)
    {
        return exportExcelBytes(list, sheetName, StringUtils.EMPTY);
    }

    /**
     * 导出为内存字节，供异步任务持久化与跨实例下载。
     *
     * @param list 导出数据集合
     * @param sheetName 工作表名称
     * @param title 标题
     * @return xlsx 字节
     */
    public byte[] exportExcelBytes(List<T> list, String sheetName, String title)
    {
        this.init(list, sheetName, title, Type.EXPORT);
        try (ByteArrayOutputStream out = new ByteArrayOutputStream())
        {
            writeSheet();
            wb.write(out);
            return out.toByteArray();
        }
        catch (IOException e)
        {
            log.error("导出Excel字节异常{}", e.getMessage());
            throw new UtilException("导出Excel失败，请联系网站管理员！", e);
        }
        finally
        {
            IOUtils.closeQuietly(wb);
        }
    }

    /**
     * 多 Sheet 导出 —— 将多个不同类型的数据集合写入同一 Excel，直接输出到 HttpServletResponse
     *
     * @param response HTTP 响应
     * @param sheets   Sheet 描述列表
     */
    public static void exportMultiSheet(HttpServletResponse response, List<ExcelSheet<?>> sheets)
    {
        if (sheets == null || sheets.isEmpty())
        {
            return;
        }
        SXSSFWorkbook wb = buildWorkbook(sheets);
        try
        {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            wb.write(response.getOutputStream());
        }
        catch (Exception e)
        {
            log.error("多Sheet导出Excel异常{}", e.getMessage());
        }
        finally
        {
            IOUtils.closeQuietly(wb);
        }
    }

    /**
     * 多 Sheet 导出 —— 将多个不同类型的数据集合写入同一 Excel，生成文件并返回下载地址
     *
     * @param sheets Sheet 描述列表
     * @return AjaxResult（含文件下载地址）
     */
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public static AjaxResult exportMultiSheet(List<ExcelSheet<?>> sheets)
    {
        if (sheets == null || sheets.isEmpty())
        {
            return AjaxResult.error("导出数据不能为空");
        }
        SXSSFWorkbook wb = buildWorkbook(sheets);
        OutputStream out = null;
        try
        {
            ExcelUtil firstUtil = new ExcelUtil(sheets.get(0).getClazz());
            String filename = firstUtil.encodingFilename(sheets.get(0).getSheetName());
            out = new FileOutputStream(firstUtil.getAbsoluteFile(filename));
            wb.write(out);
            return AjaxResult.success(filename);
        }
        catch (Exception e)
        {
            log.error("多Sheet导出Excel异常{}", e.getMessage());
            throw new UtilException("导出Excel失败，请联系网站管理员！");
        }
        finally
        {
            IOUtils.closeQuietly(wb);
            IOUtils.closeQuietly(out);
        }
    }

    /**
     * 构建多 Sheet Workbook —— 创建 SXSSFWorkbook 并将所有 Sheet 数据写入
     *
     * @param sheets Sheet 描述列表
     * @return 已写入所有 Sheet 数据的 SXSSFWorkbook
     */
    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static SXSSFWorkbook buildWorkbook(List<ExcelSheet<?>> sheets)
    {
        SXSSFWorkbook wb = new SXSSFWorkbook(500);
        for (ExcelSheet<?> excelSheet : sheets)
        {
            ExcelUtil util = new ExcelUtil(excelSheet.getClazz());
            util.initWithWorkbook(wb, excelSheet.getList(), excelSheet.getSheetName(), excelSheet.getTitle());
            util.writeSheet();
        }
        return wb;
    }

    /**
     * 使用外部传入的 Workbook 初始化（多 Sheet 导出专用）
     * 与 init() 的区别：不新建 Workbook，而是在已有 wb 上追加新 Sheet
     *
     * @param wb        已有工作簿
     * @param list      数据集合
     * @param sheetName Sheet 名称
     * @param title     大标题（可为空）
     */
    private void initWithWorkbook(SXSSFWorkbook wb, List<T> list, String sheetName, String title)
    {
        ExcelExportSupport.initWithWorkbook(this, wb, list, sheetName, title);
    }

    /**
     * 对list数据源将其里面的数据导入到excel表单
     * 
     * @param sheetName 工作表的名称
     * @return 结果
     */
    public AjaxResult importTemplateExcel(String sheetName)
    {
        return importTemplateExcel(sheetName, StringUtils.EMPTY);
    }

    /**
     * 对list数据源将其里面的数据导入到excel表单
     * 
     * @param sheetName 工作表的名称
     * @param title 标题
     * @return 结果
     */
    public AjaxResult importTemplateExcel(String sheetName, String title)
    {
        this.init(null, sheetName, title, Type.IMPORT);
        return exportExcel();
    }

    /**
     * 对list数据源将其里面的数据导入到excel表单
     * 
     * @param sheetName 工作表的名称
     * @return 结果
     */
    public void importTemplateExcel(HttpServletResponse response, String sheetName)
    {
        importTemplateExcel(response, sheetName, StringUtils.EMPTY);
    }

    /**
     * 对list数据源将其里面的数据导入到excel表单
     * 
     * @param sheetName 工作表的名称
     * @param title 标题
     * @return 结果
     */
    public void importTemplateExcel(HttpServletResponse response, String sheetName, String title)
    {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        this.init(null, sheetName, title, Type.IMPORT);
        exportExcel(response);
    }

    /**
     * 对list数据源将其里面的数据导入到excel表单
     * 
     * @return 结果
     */
    private void exportExcel(HttpServletResponse response)
    {
        try
        {
            writeSheet();
            wb.write(response.getOutputStream());
        }
        catch (Exception e)
        {
            log.error("导出Excel异常{}", e.getMessage());
        }
        finally
        {
            IOUtils.closeQuietly(wb);
        }
    }

    /**
     * 对list数据源将其里面的数据导入到excel表单
     * 
     * @return 结果
     */
    private AjaxResult exportExcel()
    {
        OutputStream out = null;
        try
        {
            writeSheet();
            String filename = encodingFilename(sheetName);
            out = new FileOutputStream(getAbsoluteFile(filename));
            wb.write(out);
            return AjaxResult.success(filename);
        }
        catch (Exception e)
        {
            log.error("导出Excel异常{}", e.getMessage());
            throw new UtilException("导出Excel失败，请联系网站管理员！");
        }
        finally
        {
            IOUtils.closeQuietly(wb);
            IOUtils.closeQuietly(out);
        }
    }

    /**
     * 创建写入数据到Sheet
     */
    private void writeSheet()
    {
        ExcelSheetWriter.writeSheet(this);
    }

    /**
     * 创建单元格
     */
    Cell createHeadCell(Excel attr, Row row, int column)
    {
        return ExcelCellWriter.createHeadCell(this, attr, row, column);
    }

    /**
     * 添加单元格
     */
    Cell addCell(Excel attr, Row row, T vo, Field field, int column)
    {
        return ExcelCellWriter.addCell(this, attr, row, vo, field, column);
    }

    /**
     * 使用自定义格式，同时避免样式污染
     * 
     * @param cellStyle 从此样式复制
     * @param format 格式匹配的字符串
     * @return 格式化后CellStyle对象
     */
    private CellStyle createCellStyle(CellStyle cellStyle, String format)
    {
        String key = cellStyle.getIndex() + "|" + format;
        CellStyle cached = cellStyleCache.get(key);
        if (cached != null)
        {
            return cached;
        }
        CellStyle style = wb.createCellStyle();
        style.cloneStyleFrom(cellStyle);
        style.setDataFormat(wb.getCreationHelper().createDataFormat().getFormat(format));
        cellStyleCache.put(key, style);
        return style;
    }

    /**
     * 数据处理器
     * 
     * @param value 数据值
     * @param excel 数据注解
     * @return
     */
    String dataFormatHandlerAdapter(Object value, Excel excel, Cell cell)
    {
        return ExcelCellUtils.formatValue(value, excel, cell, this.wb);
    }

    /**
     * 创建统计行
     */
    void addStatisticsRow()
    {
        ExcelCellWriter.addStatisticsRow(sheet, styles, statistics);
    }

    /**
     * 编码文件名
     */
    String encodingFilename(String filename)
    {
        return ExcelDownloadUtils.encodingFilename(filename);
    }

    /**
     * 获取下载路径
     * 
     * @param filename 文件名称
     */
    String getAbsoluteFile(String filename)
    {
        return ExcelDownloadUtils.getAbsoluteFile(filename);
    }

    /**
     * 得到所有定义字段
     */
    void createExcelField()
    {
        ExcelFieldDiscovery.Result result = ExcelFieldDiscovery.discover(clazz, type, includeFields, excludeFields);
        this.fields = result.getFields().stream()
                .sorted(Comparator.comparing(objects -> ((Excel) objects[1]).sort()))
                .collect(Collectors.toList());
        this.subMethods = result.getSubMethods();
        this.subFieldsMap = result.getSubFieldsMap();
        this.maxHeight = getRowHeight();
    }

    /**
     * 获取字段注解信息
     */
    List<Object[]> getFields()
    {
        ExcelFieldDiscovery.Result result = ExcelFieldDiscovery.discover(clazz, type, includeFields, excludeFields);
        this.subMethods = result.getSubMethods();
        this.subFieldsMap = result.getSubFieldsMap();
        return result.getFields();
    }

    /**
     * 根据注解获取最大行高
     */
    short getRowHeight()
    {
        return ExcelFieldDiscovery.maxRowHeight(this.fields);
    }

    /**
     * 创建工作表
     * 
     * @param sheetNo sheet数量
     * @param index 序号
     */
    void createSheet(int sheetNo, int index)
    {
        ExcelExportSupport.createSheet(this, sheetNo, index);
    }

    /**
     * 是否有对象的子列表
     */
    boolean isSubList()
    {
        return ExcelFieldDiscovery.isSubList(subFieldsMap);
    }

    /**
     * 是否有对象的子列表，集合不为空
     */
    boolean isSubListValue(T vo)
    {
        return !StringUtils.isEmpty(subFieldsMap) && getListCellValue(vo) > 0;
    }

    /**
     * 获取集合的值
     */
    int getListCellValue(Object obj)
    {
        return ExcelFieldDiscovery.getListCellValue(subMethods, obj);
    }
}
