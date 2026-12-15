package com.yu.system.facade;

import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.system.service.impl.SysConfigServiceImpl;
import com.yu.system.service.impl.SysDictTypeServiceImpl;
import com.yu.system.service.impl.SysDictDataServiceImpl;
import com.yu.system.service.impl.SysDataClassServiceImpl;

/**
 * 系统域配置门面（A-2）：只验证逐方法原样委托。
 *
 * @author cjlu
 */
@ExtendWith(MockitoExtension.class)
class SystemConfigFacadeImplTest
{
    @Mock
    private SysConfigServiceImpl sysConfigServiceImpl;

    @Mock
    private SysDictTypeServiceImpl sysDictTypeServiceImpl;

    @Mock
    private SysDictDataServiceImpl sysDictDataServiceImpl;

    @Mock
    private SysDataClassServiceImpl sysDataClassServiceImpl;

    @InjectMocks
    private SystemConfigFacadeImpl facade;

    @Test
    @DisplayName("SysConfigServiceImpl 方法原样委托")
    void delegates_SysConfigServiceImpl()
    {
        facade.selectCaptchaEnabled();
        verify(sysConfigServiceImpl).selectCaptchaEnabled();

        facade.selectConfigByKey(null);
        verify(sysConfigServiceImpl).selectConfigByKey(null);

        facade.checkConfigKeyUnique(null);
        verify(sysConfigServiceImpl).checkConfigKeyUnique(null);

        facade.deleteConfigByIds((Long[]) null);
        verify(sysConfigServiceImpl).deleteConfigByIds((Long[]) null);

        facade.insertConfig(null);
        verify(sysConfigServiceImpl).insertConfig(null);

        facade.resetConfigCache();
        verify(sysConfigServiceImpl).resetConfigCache();

        facade.selectConfigById(0L);
        verify(sysConfigServiceImpl).selectConfigById(0L);

        facade.selectConfigList(null);
        verify(sysConfigServiceImpl).selectConfigList(null);

        facade.updateConfig(null);
        verify(sysConfigServiceImpl).updateConfig(null);
    }

    @Test
    @DisplayName("SysDictTypeServiceImpl 方法原样委托")
    void delegates_SysDictTypeServiceImpl()
    {
        facade.selectDictDataByType(null);
        verify(sysDictTypeServiceImpl).selectDictDataByType(null);

        facade.checkDictTypeUnique(null);
        verify(sysDictTypeServiceImpl).checkDictTypeUnique(null);

        facade.deleteDictTypeByIds((Long[]) null);
        verify(sysDictTypeServiceImpl).deleteDictTypeByIds((Long[]) null);

        facade.insertDictType(null);
        verify(sysDictTypeServiceImpl).insertDictType(null);

        facade.resetDictCache();
        verify(sysDictTypeServiceImpl).resetDictCache();

        facade.selectDictTypeAll();
        verify(sysDictTypeServiceImpl).selectDictTypeAll();

        facade.selectDictTypeById(0L);
        verify(sysDictTypeServiceImpl).selectDictTypeById(0L);

        facade.selectDictTypeList(null);
        verify(sysDictTypeServiceImpl).selectDictTypeList(null);

        facade.updateDictType(null);
        verify(sysDictTypeServiceImpl).updateDictType(null);
    }

    @Test
    @DisplayName("SysDictDataServiceImpl 方法原样委托")
    void delegates_SysDictDataServiceImpl()
    {
        facade.deleteDictDataByIds((Long[]) null);
        verify(sysDictDataServiceImpl).deleteDictDataByIds((Long[]) null);

        facade.insertDictData(null);
        verify(sysDictDataServiceImpl).insertDictData(null);

        facade.selectDictDataById(0L);
        verify(sysDictDataServiceImpl).selectDictDataById(0L);

        facade.selectDictDataList(null);
        verify(sysDictDataServiceImpl).selectDictDataList(null);

        facade.updateDictData(null);
        verify(sysDictDataServiceImpl).updateDictData(null);
    }

    @Test
    @DisplayName("SysDataClassServiceImpl 方法原样委托")
    void delegates_SysDataClassServiceImpl()
    {
        facade.checkColumnUnique(null);
        verify(sysDataClassServiceImpl).checkColumnUnique(null);

        facade.deleteDataClassByIds((Long[]) null);
        verify(sysDataClassServiceImpl).deleteDataClassByIds((Long[]) null);

        facade.insertDataClass(null);
        verify(sysDataClassServiceImpl).insertDataClass(null);

        facade.selectDataClassById(0L);
        verify(sysDataClassServiceImpl).selectDataClassById(0L);

        facade.selectDataClassList(null);
        verify(sysDataClassServiceImpl).selectDataClassList(null);

        facade.updateDataClass(null);
        verify(sysDataClassServiceImpl).updateDataClass(null);
    }
}
