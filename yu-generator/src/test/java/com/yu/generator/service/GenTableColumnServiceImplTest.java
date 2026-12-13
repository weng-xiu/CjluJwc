package com.yu.generator.service;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.generator.domain.GenTableColumn;
import com.yu.generator.mapper.GenTableColumnMapper;

/**
 * 业务字段服务单元测试（G5 覆盖率爬坡 · V6.43 · yu-generator）。
 *
 * <p>{@link GenTableColumnServiceImpl} 此前零覆盖。它虽然是四行薄委托，
 * 但删除方法的入参是逗号字符串，必须由 {@code Convert.toLongArray} 转成 {@code Long[]}
 * 再交给 Mapper——转错会让「删列」静默失效（传 null 数组时 Mapper 一句都不删），
 * 所以这里把四个方法的委托与数组转换都钉住。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
class GenTableColumnServiceImplTest
{
    @Mock
    private GenTableColumnMapper genTableColumnMapper;

    @InjectMocks
    private GenTableColumnServiceImpl genTableColumnService;

    @Test
    @DisplayName("按表查询：结果原样返回，不做二次加工")
    void selectByTableIdDelegates()
    {
        List<GenTableColumn> rows = new ArrayList<>(List.of(column("student_name")));
        when(genTableColumnMapper.selectGenTableColumnListByTableId(1L)).thenReturn(rows);

        assertSame(rows, genTableColumnService.selectGenTableColumnListByTableId(1L));
    }

    @Test
    @DisplayName("新增与修改：直接委托 Mapper 并返回影响行数")
    void insertAndUpdateDelegate()
    {
        GenTableColumn target = column("student_name");
        when(genTableColumnMapper.insertGenTableColumn(target)).thenReturn(1);
        when(genTableColumnMapper.updateGenTableColumn(target)).thenReturn(1);

        assertEquals(1, genTableColumnService.insertGenTableColumn(target));
        assertEquals(1, genTableColumnService.updateGenTableColumn(target));
    }

    @Test
    @DisplayName("批量删除：逗号字符串转 Long[] 后交给 Mapper")
    void deleteConvertsIds()
    {
        when(genTableColumnMapper.deleteGenTableColumnByIds(any())).thenReturn(2);

        assertEquals(2, genTableColumnService.deleteGenTableColumnByIds("1,2"));

        ArgumentCaptor<Long[]> captor = ArgumentCaptor.forClass(Long[].class);
        verify(genTableColumnMapper).deleteGenTableColumnByIds(captor.capture());
        assertEquals(2, captor.getValue().length);
        assertEquals(1L, captor.getValue()[0]);
        assertEquals(2L, captor.getValue()[1]);
    }

    private static GenTableColumn column(String columnName)
    {
        GenTableColumn column = new GenTableColumn();
        column.setColumnName(columnName);
        column.setJavaField(com.yu.common.utils.text.StringUtils.toCamelCase(columnName));
        return column;
    }
}
