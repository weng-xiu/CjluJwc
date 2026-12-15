package com.yu.system.facade;

import com.yu.common.core.domain.entity.SysDictData;
import com.yu.common.core.domain.entity.SysDictType;
import com.yu.system.domain.SysConfig;
import com.yu.system.domain.SysDataClass;
import java.util.List;

/**
 * 系统域配置门面（A-2）。
 *
 * <p>管理端只通过本门面使用参数、字典、数据分类与验证码开关能力，不再直接依赖 system 服务实现。</p>
 *
 * @author cjlu
 */
public interface SystemConfigFacade
{
    /** 委托 {@code SysConfigServiceImpl#selectCaptchaEnabled}。 */
    boolean selectCaptchaEnabled();

    /** 委托 {@code SysConfigServiceImpl#selectConfigByKey}。 */
    String selectConfigByKey(String configKey);

    /** 委托 {@code SysConfigServiceImpl#checkConfigKeyUnique}。 */
    boolean checkConfigKeyUnique(SysConfig config);

    /** 委托 {@code SysConfigServiceImpl#deleteConfigByIds}。 */
    void deleteConfigByIds(Long[] configIds);

    /** 委托 {@code SysConfigServiceImpl#insertConfig}。 */
    int insertConfig(SysConfig config);

    /** 委托 {@code SysConfigServiceImpl#resetConfigCache}。 */
    void resetConfigCache();

    /** 委托 {@code SysConfigServiceImpl#selectConfigById}。 */
    SysConfig selectConfigById(Long configId);

    /** 委托 {@code SysConfigServiceImpl#selectConfigList}。 */
    List<SysConfig> selectConfigList(SysConfig config);

    /** 委托 {@code SysConfigServiceImpl#updateConfig}。 */
    int updateConfig(SysConfig config);

    /** 委托 {@code SysDictTypeServiceImpl#selectDictDataByType}。 */
    List<SysDictData> selectDictDataByType(String dictType);

    /** 委托 {@code SysDictTypeServiceImpl#checkDictTypeUnique}。 */
    boolean checkDictTypeUnique(SysDictType dict);

    /** 委托 {@code SysDictTypeServiceImpl#deleteDictTypeByIds}。 */
    void deleteDictTypeByIds(Long[] dictIds);

    /** 委托 {@code SysDictTypeServiceImpl#insertDictType}。 */
    int insertDictType(SysDictType dict);

    /** 委托 {@code SysDictTypeServiceImpl#resetDictCache}。 */
    void resetDictCache();

    /** 委托 {@code SysDictTypeServiceImpl#selectDictTypeAll}。 */
    List<SysDictType> selectDictTypeAll();

    /** 委托 {@code SysDictTypeServiceImpl#selectDictTypeById}。 */
    SysDictType selectDictTypeById(Long dictId);

    /** 委托 {@code SysDictTypeServiceImpl#selectDictTypeList}。 */
    List<SysDictType> selectDictTypeList(SysDictType dictType);

    /** 委托 {@code SysDictTypeServiceImpl#updateDictType}。 */
    int updateDictType(SysDictType dict);

    /** 委托 {@code SysDictDataServiceImpl#deleteDictDataByIds}。 */
    void deleteDictDataByIds(Long[] dictCodes);

    /** 委托 {@code SysDictDataServiceImpl#insertDictData}。 */
    int insertDictData(SysDictData data);

    /** 委托 {@code SysDictDataServiceImpl#selectDictDataById}。 */
    SysDictData selectDictDataById(Long dictCode);

    /** 委托 {@code SysDictDataServiceImpl#selectDictDataList}。 */
    List<SysDictData> selectDictDataList(SysDictData dictData);

    /** 委托 {@code SysDictDataServiceImpl#updateDictData}。 */
    int updateDictData(SysDictData data);

    /** 委托 {@code SysDataClassServiceImpl#checkColumnUnique}。 */
    boolean checkColumnUnique(SysDataClass dataClass);

    /** 委托 {@code SysDataClassServiceImpl#deleteDataClassByIds}。 */
    int deleteDataClassByIds(Long[] classIds);

    /** 委托 {@code SysDataClassServiceImpl#insertDataClass}。 */
    int insertDataClass(SysDataClass dataClass);

    /** 委托 {@code SysDataClassServiceImpl#selectDataClassById}。 */
    SysDataClass selectDataClassById(Long classId);

    /** 委托 {@code SysDataClassServiceImpl#selectDataClassList}。 */
    List<SysDataClass> selectDataClassList(SysDataClass dataClass);

    /** 委托 {@code SysDataClassServiceImpl#updateDataClass}。 */
    int updateDataClass(SysDataClass dataClass);
}
