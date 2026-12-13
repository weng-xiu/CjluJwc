package com.yu.generator.controller;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.test.util.ReflectionTestUtils;

import com.github.pagehelper.PageHelper;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.generator.config.GenConfig;
import com.yu.generator.domain.GenTable;
import com.yu.generator.domain.GenTableColumn;
import com.yu.generator.service.GenTableColumnServiceImpl;
import com.yu.generator.service.GenTableServiceImpl;

/**
 * 代码生成控制器契约测试（G5 覆盖率爬坡 · yu-generator）。
 *
 * <p>使用 MockMvc standalone 验证路由、参数绑定、分页响应、ZIP 下载头与建表 SQL 边界；
 * 服务层全部 mock，不连接数据库，也不向工作区生成代码。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
class GenControllerMockMvcTest
{
    @Mock
    private GenTableServiceImpl genTableService;

    @Mock
    private GenTableColumnServiceImpl genTableColumnService;

    @InjectMocks
    private GenController controller;

    private MockMvc mockMvc;

    private boolean originalAllowOverwrite;

    @BeforeEach
    void setUp()
    {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
        originalAllowOverwrite = GenConfig.isAllowOverwrite();
    }

    @AfterEach
    void tearDown()
    {
        GenConfig.allowOverwrite = originalAllowOverwrite;
        PageHelper.clearPage();
    }

    private static GenTable table(Long id, String name)
    {
        GenTable table = new GenTable();
        table.setTableId(id);
        table.setTableName(name);
        table.setTableComment("测试表");
        return table;
    }

    @Test
    @DisplayName("业务列表与数据库列表：绑定查询条件并返回分页行")
    void listEndpoints_bindFiltersAndReturnRows() throws Exception
    {
        when(genTableService.selectGenTableList(any(GenTable.class)))
                .thenReturn(List.of(table(1L, "demo")));
        when(genTableService.selectDbTableList(any(GenTable.class)))
                .thenReturn(List.of(table(2L, "db_demo")));

        mockMvc.perform(get("/tool/gen/list").param("tableName", "demo").param("pageNum", "1").param("pageSize", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.rows[0].tableName").value("demo"));
        mockMvc.perform(get("/tool/gen/db/list").param("tableName", "db_"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rows[0].tableName").value("db_demo"));

        ArgumentCaptor<GenTable> businessQuery = ArgumentCaptor.forClass(GenTable.class);
        ArgumentCaptor<GenTable> databaseQuery = ArgumentCaptor.forClass(GenTable.class);
        verify(genTableService).selectGenTableList(businessQuery.capture());
        verify(genTableService).selectDbTableList(databaseQuery.capture());
        assertEquals("demo", businessQuery.getValue().getTableName());
        assertEquals("db_", databaseQuery.getValue().getTableName());
    }

    @Test
    @DisplayName("生成详情：返回当前表、字段和全部表，列接口独立返回字段行")
    void detailAndColumnEndpoints_returnExpectedSections() throws Exception
    {
        GenTable info = table(1L, "demo");
        List<GenTable> tables = List.of(info);
        GenTableColumn column = new GenTableColumn();
        column.setColumnId(2L);
        column.setColumnName("id");
        when(genTableService.selectGenTableById(1L)).thenReturn(info);
        when(genTableService.selectGenTableAll()).thenReturn(tables);
        when(genTableColumnService.selectGenTableColumnListByTableId(1L)).thenReturn(List.of(column));

        mockMvc.perform(get("/tool/gen/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.info.tableName").value("demo"))
                .andExpect(jsonPath("$.data.rows[0].columnName").value("id"))
                .andExpect(jsonPath("$.data.tables[0].tableId").value(1));
        mockMvc.perform(get("/tool/gen/column/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.rows[0].columnName").value("id"));
    }

    @Test
    @DisplayName("导入表：逗号拆分表名并透传前端模板与操作人")
    void importTable_splitsNamesAndPassesOperator() throws Exception
    {
        List<GenTable> imported = List.of(table(1L, "a"), table(2L, "b"));
        when(genTableService.selectDbTableListByNames(new String[] { "a", "b" })).thenReturn(imported);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            mockMvc.perform(post("/tool/gen/importTable")
                            .param("tables", "a,b").param("tplWebType", "element-ui"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
            verify(genTableService).importGenTable(imported, "element-ui", "tester");
        }
    }

    @Test
    @DisplayName("创建表：仅导入实际创建成功的 MySQL 表")
    void createTable_importsOnlySuccessfulCreateStatements() throws Exception
    {
        when(genTableService.createTable(anyString()))
                .thenAnswer(invocation -> {
                    String sql = invocation.getArgument(0);
                    return !sql.contains("failed");
                });
        List<GenTable> imported = List.of(table(1L, "created_ok"));
        when(genTableService.selectDbTableListByNames(new String[] { "created_ok" })).thenReturn(imported);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            mockMvc.perform(post("/tool/gen/createTable")
                            .param("sql", "CREATE TABLE created_ok (id bigint); CREATE TABLE created_failed (id bigint)")
                            .param("tplWebType", "element-plus"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
            verify(genTableService).selectDbTableListByNames(new String[] { "created_ok" });
            verify(genTableService).importGenTable(imported, "element-plus", "tester");
        }
    }

    @Test
    @DisplayName("创建表：环境禁用时直接拒绝，不解析 SQL 也不触达数据库")
    void createTable_rejectedWhenDisabled() throws Exception
    {
        boolean original = GenConfig.isCreateTableEnabled();
        try
        {
            ReflectionTestUtils.setField(GenConfig.class, "createTableEnabled", false);
            mockMvc.perform(post("/tool/gen/createTable")
                            .param("sql", "CREATE TABLE demo (id bigint)")
                            .param("tplWebType", "element-ui"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(500))
                    .andExpect(jsonPath("$.msg").value("当前环境已禁用建表功能"));
            verifyNoInteractions(genTableService);
        }
        finally
        {
            ReflectionTestUtils.setField(GenConfig.class, "createTableEnabled", original);
        }
    }

    @Test
    @DisplayName("创建表：敏感关键字与非法 SQL 返回统一错误且不触达数据库")
    void createTable_rejectsSensitiveOrMalformedSql() throws Exception
    {
        mockMvc.perform(post("/tool/gen/createTable")
                        .param("sql", "CREATE TABLE demo (id bigint) /* forbidden */")
                        .param("tplWebType", "element-ui"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.msg").value("创建表结构异常"));
        mockMvc.perform(post("/tool/gen/createTable")
                        .param("sql", "this is not sql")
                        .param("tplWebType", "element-ui"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.msg").value("创建表结构异常"));
        verifyNoInteractions(genTableService);
    }

    @Test
    @DisplayName("创建表：非建表语句被忽略，不执行创建也不导入")
    void createTable_ignoresNonCreateStatements() throws Exception
    {
        when(genTableService.selectDbTableListByNames(new String[0])).thenReturn(List.of());

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            mockMvc.perform(post("/tool/gen/createTable")
                            .param("sql", "SELECT 1")
                            .param("tplWebType", "element-ui"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
            verify(genTableService, never()).createTable(anyString());
            verify(genTableService).importGenTable(List.of(), "element-ui", "tester");
        }
    }

    @Test
    @DisplayName("编辑配置：先校验再更新，缺少必填字段由 Bean Validation 拒绝")
    void editSave_validatesBeforeUpdate() throws Exception
    {
        mockMvc.perform(put("/tool/gen")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tableName\":\"demo\",\"tableComment\":\"测试表\",\"className\":\"Demo\","
                                + "\"packageName\":\"com.yu.demo\",\"moduleName\":\"demo\",\"businessName\":\"demo\","
                                + "\"functionName\":\"演示\",\"functionAuthor\":\"tester\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        ArgumentCaptor<GenTable> captor = ArgumentCaptor.forClass(GenTable.class);
        verify(genTableService).validateEdit(captor.capture());
        verify(genTableService).updateGenTable(captor.capture());
        assertEquals("Demo", captor.getValue().getClassName());

        mockMvc.perform(put("/tool/gen")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("删除与同步：逗号路径绑定 ID 数组，表名原样透传")
    void removeAndSynchDb_bindPathVariables() throws Exception
    {
        mockMvc.perform(delete("/tool/gen/1,2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        ArgumentCaptor<Long[]> ids = ArgumentCaptor.forClass(Long[].class);
        verify(genTableService).deleteGenTableByIds(ids.capture());
        assertArrayEquals(new Long[] { 1L, 2L }, ids.getValue());

        mockMvc.perform(get("/tool/gen/synchDb/demo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        verify(genTableService).synchDb("demo");
    }

    @Test
    @DisplayName("预览代码：服务层文件映射原样放入 data")
    void preview_returnsCodeMap() throws Exception
    {
        Map<String, String> files = Map.of("Demo.java", "public class Demo {}", "demo.ts", "export const demo = 1;");
        when(genTableService.previewCode(1L)).thenReturn(files);

        mockMvc.perform(get("/tool/gen/preview/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data['Demo.java']").value("public class Demo {}"))
                .andExpect(jsonPath("$.data['demo.ts']").value("export const demo = 1;"));
    }

    @Test
    @DisplayName("单表下载：返回 ZIP 字节、附件名、跨域与长度响应头")
    void download_writesZipResponseHeadersAndBytes() throws Exception
    {
        byte[] zip = "zip-bytes".getBytes(StandardCharsets.UTF_8);
        when(genTableService.downloadCode("demo")).thenReturn(zip);

        mockMvc.perform(get("/tool/gen/download/demo"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"ruoyi.zip\""))
                .andExpect(header().string("Access-Control-Allow-Origin", "*"))
                .andExpect(header().string("Access-Control-Expose-Headers", "Content-Disposition"))
                .andExpect(header().string("Content-Length", String.valueOf(zip.length)))
                .andExpect(content().contentType("application/octet-stream; charset=UTF-8"))
                .andExpect(content().bytes(zip));
    }

    @Test
    @DisplayName("本地生成：关闭覆盖时拒绝且不调用服务，开启时执行生成")
    void genCode_honorsOverwriteSwitch() throws Exception
    {
        GenConfig.allowOverwrite = false;
        mockMvc.perform(get("/tool/gen/genCode/demo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.msg").value("【系统预设】不允许生成文件覆盖到本地"));
        verify(genTableService, never()).generatorCode(anyString());

        GenConfig.allowOverwrite = true;
        mockMvc.perform(get("/tool/gen/genCode/demo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        verify(genTableService).generatorCode("demo");
    }

    @Test
    @DisplayName("批量下载：逗号表名绑定为数组并复用 ZIP 响应链路")
    void batchGenCode_splitsTablesAndDownloads() throws Exception
    {
        byte[] zip = new byte[] { 1, 2, 3 };
        when(genTableService.downloadCode(new String[] { "a", "b" })).thenReturn(zip);

        mockMvc.perform(get("/tool/gen/batchGenCode").param("tables", "a,b"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"ruoyi.zip\""))
                .andExpect(content().bytes(zip));

        ArgumentCaptor<String[]> tables = ArgumentCaptor.forClass(String[].class);
        verify(genTableService).downloadCode(tables.capture());
        assertArrayEquals(new String[] { "a", "b" }, tables.getValue());
    }
}
