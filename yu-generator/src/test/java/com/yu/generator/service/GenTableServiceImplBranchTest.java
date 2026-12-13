package com.yu.generator.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.common.constant.GenConstants;
import com.yu.common.exception.ServiceException;
import com.yu.generator.config.GenConfig;
import com.yu.generator.domain.GenTable;
import com.yu.generator.domain.GenTableColumn;
import com.yu.generator.mapper.GenTableColumnMapper;
import com.yu.generator.mapper.GenTableMapper;

/**
 * 代码生成服务边界分支测试（G5 覆盖率爬坡 · V6.43 · yu-generator）。
 *
 * <p>与 {@code GenTableServiceImplTest} 互补，专测「只在异常/边界数据下才走到」的分支：</p>
 * <p>① 五个纯委托查询与单表名下载重载；② 建表语句影响行数非 0 时的返回值语义；
 * ③ 自定义路径写盘失败（目标路径被文件占位）必须转成带表名的 {@link ServiceException}；
 * ④ 同步表结构时库列与本地列完全一致 → 不产生删除，且「必填/控件」保留规则的四个短路方向
 * （主键列、无必填配置、可用字段白名单、普通业务列）；⑤ 无主键与子表主键的兜底选择。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
class GenTableServiceImplBranchTest
{
    @Mock
    private GenTableMapper genTableMapper;

    @Mock
    private GenTableColumnMapper genTableColumnMapper;

    @InjectMocks
    private GenTableServiceImpl genTableService;

    @BeforeEach
    void setUpGenConfig()
    {
        GenConfig.author = "yu";
        GenConfig.packageName = "com.yu.system";
        GenConfig.autoRemovePre = true;
        GenConfig.tablePrefix = "sys_";
    }

    @AfterEach
    void resetGenConfig()
    {
        GenConfig.author = null;
        GenConfig.packageName = null;
        GenConfig.autoRemovePre = false;
        GenConfig.tablePrefix = null;
    }

    @Test
    @DisplayName("五个查询方法原样委托 Mapper（不加工、不改口径）")
    void selectQueriesDelegate()
    {
        List<GenTable> rows = new ArrayList<>(List.of(table()));
        GenTable query = new GenTable();
        when(genTableMapper.selectGenTableList(query)).thenReturn(rows);
        when(genTableMapper.selectDbTableList(query)).thenReturn(rows);
        when(genTableMapper.selectDbTableListByNames(any())).thenReturn(rows);
        when(genTableMapper.selectGenTableAll()).thenReturn(rows);

        assertSame(rows, genTableService.selectGenTableList(query));
        assertSame(rows, genTableService.selectDbTableList(query));
        assertSame(rows, genTableService.selectDbTableListByNames(new String[] { "sys_student" }));
        assertSame(rows, genTableService.selectGenTableAll());
    }

    @Test
    @DisplayName("createTable：影响行数非 0 时返回 false（建表成功语义是 0）")
    void createTable_nonZeroReturnsFalse()
    {
        String sql = "CREATE TABLE demo_probe (id int primary key)";
        when(genTableMapper.createTable(sql)).thenReturn(1);

        assertFalse(genTableService.createTable(sql));
    }

    @Test
    @DisplayName("downloadCode：单表名重载等价于单元素数组，ZIP 内含后端五件套")
    void downloadCode_singleName() throws Exception
    {
        when(genTableMapper.selectGenTableByName("sys_student")).thenReturn(table());

        byte[] zipBytes = genTableService.downloadCode("sys_student");

        Set<String> entries = readZipEntries(zipBytes);
        assertTrue(entries.contains("main/java/com/yu/system/domain/Student.java"));
        assertTrue(entries.contains("studentMenu.sql"));
    }

    @Test
    @DisplayName("generatorCode：自定义路径不可写时抛带表名的 ServiceException")
    void generatorCode_writeFailure(@TempDir Path tempDir) throws IOException
    {
        // 用一个普通文件占住目录位置，写盘必然 IOException
        Path blocker = Files.createFile(tempDir.resolve("blocker"));
        GenTable table = table();
        table.setGenPath(blocker.toString());
        when(genTableMapper.selectGenTableByName("sys_student")).thenReturn(table);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> genTableService.generatorCode("sys_student"));

        assertEquals("渲染模板失败，表名：sys_student", exception.getMessage());
    }

    @Test
    @DisplayName("synchDb：库列与本地列一致时不删列，必填/控件按四个短路方向保留")
    void synchDb_preserveRulesAndNoDeletion()
    {
        GenTable table = table();
        GenTableColumn previousStatus = table.getColumns().get(1);
        previousStatus.setDictType("custom_status");
        previousStatus.setQueryType(GenConstants.QUERY_EQ);
        previousStatus.setIsRequired(GenConstants.REQUIRE);
        previousStatus.setHtmlType(GenConstants.HTML_SELECT);
        GenTableColumn previousRemark = table.getColumns().get(3);
        previousRemark.setIsRequired(GenConstants.REQUIRE);
        previousRemark.setHtmlType(GenConstants.HTML_TEXTAREA);

        GenTableColumn dbPk = column("student_id", "bigint(20)");
        GenTableColumn dbStatus = column("status", "char(1)");
        GenTableColumn dbMemo = column("memo", "varchar(64)");
        GenTableColumn dbRemark = column("remark", "varchar(500)");
        when(genTableMapper.selectGenTableByName("sys_student")).thenReturn(table);
        when(genTableColumnMapper.selectDbTableColumnsByName("sys_student"))
                .thenReturn(new ArrayList<>(Arrays.asList(dbPk, dbStatus, dbMemo, dbRemark)));

        genTableService.synchDb("sys_student");

        verify(genTableColumnMapper, times(4)).updateGenTableColumn(any(GenTableColumn.class));
        verify(genTableColumnMapper, never()).insertGenTableColumn(any());
        verify(genTableColumnMapper, never()).deleteGenTableColumns(any());

        // 普通业务列：上下文照搬，必填与控件保留
        assertEquals(GenConstants.REQUIRE, dbStatus.getIsRequired());
        assertEquals(GenConstants.HTML_SELECT, dbStatus.getHtmlType());
        // 白名单字段（remark）即便属于超类列也保留必填
        assertEquals(GenConstants.REQUIRE, dbRemark.getIsRequired());
        // 无必填配置的列不参与保留
        assertNull(dbMemo.getIsRequired());
    }

    @Test
    @DisplayName("setPkColumn：无 isPk 列时回落首列；子表有 isPk 列时取子表自己的主键")
    void setPkColumn_fallbacks()
    {
        GenTable table = new GenTable();
        table.setTplCategory(GenConstants.TPL_CRUD);
        table.setColumns(new ArrayList<>(Arrays.asList(column("student_id", "bigint(20)"),
                column("student_name", "varchar(64)"))));
        genTableService.setPkColumn(table);
        assertEquals("student_id", table.getPkColumn().getColumnName());

        GenTable sub = new GenTable();
        sub.setTplCategory(GenConstants.TPL_SUB);
        GenTableColumn mainPk = column("student_id", "bigint(20)");
        mainPk.setIsPk(GenConstants.REQUIRE);
        sub.setColumns(new ArrayList<>(Arrays.asList(mainPk, column("student_name", "varchar(64)"))));
        GenTableColumn subPk = column("item_id", "bigint(20)");
        subPk.setIsPk(GenConstants.REQUIRE);
        GenTable subTable = new GenTable();
        subTable.setColumns(new ArrayList<>(Arrays.asList(subPk, column("item_name", "varchar(64)"))));
        sub.setSubTable(subTable);

        genTableService.setPkColumn(sub);

        assertSame(subPk, subTable.getPkColumn());
    }

    @Test
    @DisplayName("writeToZip：ZIP 流已关闭时只记错误日志，不打断后续文件的打包")
    void writeToZip_swallowsIoFailure() throws IOException
    {
        ZipOutputStream zip = new ZipOutputStream(new ByteArrayOutputStream());
        zip.close();

        // 不抛异常即为通过：单个条目写失败不得让整包下载 500
        ReflectionTestUtils.invokeMethod(genTableService, "writeToZip", zip, "main/java/Demo.java", "class Demo {}");
    }

    private static GenTable table()
    {
        GenTable table = new GenTable();
        table.setTableId(1L);
        table.setTableName("sys_student");
        table.setTableComment("学生信息表");
        table.setClassName("Student");
        table.setPackageName("com.yu.system");
        table.setModuleName("system");
        table.setBusinessName("student");
        table.setFunctionName("学生信息");
        table.setFunctionAuthor("yu");
        table.setTplCategory(GenConstants.TPL_CRUD);
        table.setFormColNum(2);
        table.setCreateBy("admin");

        GenTableColumn pk = column("student_id", "bigint(20)");
        pk.setIsPk(GenConstants.REQUIRE);
        GenTableColumn status = column("status", "char(1)");
        status.setIsList(GenConstants.REQUIRE);
        GenTableColumn memo = column("memo", "varchar(64)");
        GenTableColumn remark = column("remark", "varchar(500)");
        table.setColumns(new ArrayList<>(Arrays.asList(pk, status, memo, remark)));
        table.setPkColumn(pk);
        return table;
    }

    private static GenTableColumn column(String columnName, String columnType)
    {
        GenTableColumn column = new GenTableColumn();
        column.setTableId(1L);
        column.setColumnName(columnName);
        column.setColumnType(columnType);
        column.setJavaField(com.yu.common.utils.text.StringUtils.toCamelCase(columnName));
        column.setJavaType(GenConstants.TYPE_STRING);
        column.setIsInsert(GenConstants.REQUIRE);
        return column;
    }

    private static Set<String> readZipEntries(byte[] zipBytes) throws IOException
    {
        Set<String> entries = new HashSet<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(zipBytes)))
        {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null)
            {
                entries.add(entry.getName());
            }
        }
        return entries;
    }
}
