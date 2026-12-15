package com.yu.system.facade;

import com.yu.common.core.domain.entity.SysDictData;
import com.yu.common.core.domain.entity.SysDictType;
import com.yu.system.domain.SysConfig;
import com.yu.system.domain.SysDataClass;
import com.yu.system.service.impl.SysConfigServiceImpl;
import com.yu.system.service.impl.SysDataClassServiceImpl;
import com.yu.system.service.impl.SysDictDataServiceImpl;
import com.yu.system.service.impl.SysDictTypeServiceImpl;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 系统域配置门面（A-2）实现：只做委托，不含业务逻辑。
 *
 * @author cjlu
 */
@Component
public class SystemConfigFacadeImpl implements SystemConfigFacade
{
    @Autowired
    private SysConfigServiceImpl sysConfigServiceImpl;

    @Autowired
    private SysDictTypeServiceImpl sysDictTypeServiceImpl;

    @Autowired
    private SysDictDataServiceImpl sysDictDataServiceImpl;

    @Autowired
    private SysDataClassServiceImpl sysDataClassServiceImpl;

    @Override
    public boolean selectCaptchaEnabled()
    {
        return sysConfigServiceImpl.selectCaptchaEnabled();
    }

    @Override
    public String selectConfigByKey(String configKey)
    {
        return sysConfigServiceImpl.selectConfigByKey(configKey);
    }

    @Override
    public boolean checkConfigKeyUnique(SysConfig config)
    {
        return sysConfigServiceImpl.checkConfigKeyUnique(config);
    }

    @Override
    public void deleteConfigByIds(Long[] configIds)
    {
        sysConfigServiceImpl.deleteConfigByIds(configIds);
    }

    @Override
    public int insertConfig(SysConfig config)
    {
        return sysConfigServiceImpl.insertConfig(config);
    }

    @Override
    public void resetConfigCache()
    {
        sysConfigServiceImpl.resetConfigCache();
    }

    @Override
    public SysConfig selectConfigById(Long configId)
    {
        return sysConfigServiceImpl.selectConfigById(configId);
    }

    @Override
    public List<SysConfig> selectConfigList(SysConfig config)
    {
        return sysConfigServiceImpl.selectConfigList(config);
    }

    @Override
    public int updateConfig(SysConfig config)
    {
        return sysConfigServiceImpl.updateConfig(config);
    }

    @Override
    public List<SysDictData> selectDictDataByType(String dictType)
    {
        return sysDictTypeServiceImpl.selectDictDataByType(dictType);
    }

    @Override
    public boolean checkDictTypeUnique(SysDictType dict)
    {
        return sysDictTypeServiceImpl.checkDictTypeUnique(dict);
    }

    @Override
    public void deleteDictTypeByIds(Long[] dictIds)
    {
        sysDictTypeServiceImpl.deleteDictTypeByIds(dictIds);
    }

    @Override
    public int insertDictType(SysDictType dict)
    {
        return sysDictTypeServiceImpl.insertDictType(dict);
    }

    @Override
    public void resetDictCache()
    {
        sysDictTypeServiceImpl.resetDictCache();
    }

    @Override
    public List<SysDictType> selectDictTypeAll()
    {
        return sysDictTypeServiceImpl.selectDictTypeAll();
    }

    @Override
    public SysDictType selectDictTypeById(Long dictId)
    {
        return sysDictTypeServiceImpl.selectDictTypeById(dictId);
    }

    @Override
    public List<SysDictType> selectDictTypeList(SysDictType dictType)
    {
        return sysDictTypeServiceImpl.selectDictTypeList(dictType);
    }

    @Override
    public int updateDictType(SysDictType dict)
    {
        return sysDictTypeServiceImpl.updateDictType(dict);
    }

    @Override
    public void deleteDictDataByIds(Long[] dictCodes)
    {
        sysDictDataServiceImpl.deleteDictDataByIds(dictCodes);
    }

    @Override
    public int insertDictData(SysDictData data)
    {
        return sysDictDataServiceImpl.insertDictData(data);
    }

    @Override
    public SysDictData selectDictDataById(Long dictCode)
    {
        return sysDictDataServiceImpl.selectDictDataById(dictCode);
    }

    @Override
    public List<SysDictData> selectDictDataList(SysDictData dictData)
    {
        return sysDictDataServiceImpl.selectDictDataList(dictData);
    }

    @Override
    public int updateDictData(SysDictData data)
    {
        return sysDictDataServiceImpl.updateDictData(data);
    }

    @Override
    public boolean checkColumnUnique(SysDataClass dataClass)
    {
        return sysDataClassServiceImpl.checkColumnUnique(dataClass);
    }

    @Override
    public int deleteDataClassByIds(Long[] classIds)
    {
        return sysDataClassServiceImpl.deleteDataClassByIds(classIds);
    }

    @Override
    public int insertDataClass(SysDataClass dataClass)
    {
        return sysDataClassServiceImpl.insertDataClass(dataClass);
    }

    @Override
    public SysDataClass selectDataClassById(Long classId)
    {
        return sysDataClassServiceImpl.selectDataClassById(classId);
    }

    @Override
    public List<SysDataClass> selectDataClassList(SysDataClass dataClass)
    {
        return sysDataClassServiceImpl.selectDataClassList(dataClass);
    }

    @Override
    public int updateDataClass(SysDataClass dataClass)
    {
        return sysDataClassServiceImpl.updateDataClass(dataClass);
    }
}
