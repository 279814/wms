package org.jeecg.modules.wms.warehouse.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.wms.config.WarehouseDictEnum;
import org.jeecg.modules.wms.warehouse.entity.WmsStorageZones;
import org.jeecg.modules.wms.warehouse.mapper.WmsStorageZonesMapper;
import org.jeecg.modules.wms.warehouse.service.IWmsStorageZonesService;
import org.springframework.stereotype.Service;

/**
 * @Description: 储区表
 * @Author: jeecg-boot
 * @Date:   2026-05-14
 * @Version: V1.0
 */
@Service
public class WmsStorageZonesServiceImpl extends ServiceImpl<WmsStorageZonesMapper, WmsStorageZones> implements IWmsStorageZonesService {

    @Override
    public void enable(String id) {
        if(StringUtils.isEmpty(id)){
            throw new JeecgBootException("参数为空");
        }
        WmsStorageZones wmsStorageZones = getById(id);
        if(wmsStorageZones == null){
            throw new JeecgBootException("储区不存在");
        }

        if(wmsStorageZones.getStatus().equals(WarehouseDictEnum.STATUS_ACTIVE.getCode())){
            throw new JeecgBootException("储区状态为“创建”或禁用时方可启用");
        }

        wmsStorageZones.setStatus(WarehouseDictEnum.STATUS_ACTIVE.getCode());
        updateById(wmsStorageZones);
    }

    @Override
    public void disable(String id) {

        if(StringUtils.isEmpty(id)){
            throw new JeecgBootException("参数为空");
        }
        WmsStorageZones wmsStorageZones = getById(id);
        if(wmsStorageZones == null){
            throw new JeecgBootException("储区不存在");
        }

        if(!wmsStorageZones.getStatus().equals(WarehouseDictEnum.STATUS_ACTIVE.getCode())){
            throw new JeecgBootException("储区状态为“启用”时方可禁用");
        }

        wmsStorageZones.setStatus(WarehouseDictEnum.STATUS_INACTIVE.getCode());
        updateById(wmsStorageZones);
    }

    @Override
    public void add(WmsStorageZones wmsStorageZones) {
        LambdaQueryWrapper<WmsStorageZones> ne = new LambdaQueryWrapper<WmsStorageZones>()
                .eq(WmsStorageZones::getZoneCode, wmsStorageZones.getZoneCode());
        if(this.count(ne) > 0){
            throw new RuntimeException("储区代码已存在");
        }
        wmsStorageZones.setStatus(WarehouseDictEnum.STATUS_CREATED.getCode());
        save(wmsStorageZones);
    }

    @Override
    public void edit(WmsStorageZones wmsStorageZones) {
        LambdaQueryWrapper<WmsStorageZones> ne = new LambdaQueryWrapper<WmsStorageZones>()
                .eq(WmsStorageZones::getZoneCode, wmsStorageZones.getZoneCode())
                .ne(WmsStorageZones::getId, wmsStorageZones.getId());
        if(this.count(ne) > 0){
            throw new RuntimeException("储区代码已存在");
        }
        updateById(wmsStorageZones);
    }
}
