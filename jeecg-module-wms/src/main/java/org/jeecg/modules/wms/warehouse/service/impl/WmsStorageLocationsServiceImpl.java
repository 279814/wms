package org.jeecg.modules.wms.warehouse.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.wms.config.WarehouseDictEnum;
import org.jeecg.modules.wms.warehouse.entity.WmsStorageLocations;
import org.jeecg.modules.wms.warehouse.mapper.WmsStorageLocationsMapper;
import org.jeecg.modules.wms.warehouse.service.IWmsStorageLocationsService;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * @Description: 储位表
 * @Author: jeecg-boot
 * @Date:   2026-05-14
 * @Version: V1.0
 */
@Service
public class WmsStorageLocationsServiceImpl extends ServiceImpl<WmsStorageLocationsMapper, WmsStorageLocations> implements IWmsStorageLocationsService {

    @Override
    public void add(WmsStorageLocations wmsStorageLocations) {
        LambdaQueryWrapper<WmsStorageLocations> queryWrapper = new LambdaQueryWrapper<WmsStorageLocations>()
                .eq(WmsStorageLocations::getLocationCode, wmsStorageLocations.getLocationCode());
        if (this.count(queryWrapper) > 0) {
            throw new RuntimeException("库位编码已存在");
        }
        wmsStorageLocations.setStatus(WarehouseDictEnum.STATUS_CREATED.getCode());
        save(wmsStorageLocations);
    }

    @Override
    public void edit(WmsStorageLocations wmsStorageLocations) {
        if (StringUtils.isEmpty(wmsStorageLocations.getId())) {
            throw new JeecgBootException("参数为空");
        }
        WmsStorageLocations dbStorageLocation = getById(wmsStorageLocations.getId());
        if (dbStorageLocation == null) {
            throw new JeecgBootException("储位不存在");
        }
        if (WarehouseDictEnum.STATUS_ACTIVE.getCode().equals(dbStorageLocation.getStatus())) {
            if (!Objects.equals(dbStorageLocation.getLocationCode(), wmsStorageLocations.getLocationCode())) {
                throw new JeecgBootException("启用的储位不允许修改库位编码");
            }
            if (!Objects.equals(dbStorageLocation.getLocationCategory(), wmsStorageLocations.getLocationCategory())) {
                throw new JeecgBootException("启用的储位不允许修改库位类别");
            }
            if (!Objects.equals(dbStorageLocation.getLocationType(), wmsStorageLocations.getLocationType())) {
                throw new JeecgBootException("启用的储位不允许修改库位类型");
            }
            if (!Objects.equals(dbStorageLocation.getStatus(), wmsStorageLocations.getStatus())) {
                throw new JeecgBootException("启用的储位不允许修改状态");
            }
            if (!Objects.equals(dbStorageLocation.getWarehouseId(), wmsStorageLocations.getWarehouseId())) {
                throw new JeecgBootException("启用的储位不允许修改所属仓库");
            }
            if (!Objects.equals(dbStorageLocation.getZoneId(), wmsStorageLocations.getZoneId())) {
                throw new JeecgBootException("启用的储位不允许修改所属库区");
            }
        }
        LambdaQueryWrapper<WmsStorageLocations> queryWrapper = new LambdaQueryWrapper<WmsStorageLocations>()
                .eq(WmsStorageLocations::getLocationCode, wmsStorageLocations.getLocationCode())
                .ne(WmsStorageLocations::getId, wmsStorageLocations.getId());
        if (this.count(queryWrapper) > 0) {
            throw new RuntimeException("库位编码已存在");
        }
        updateById(wmsStorageLocations);
    }

    @Override
    public void enable(String id) {
        if (StringUtils.isEmpty(id)) {
            throw new JeecgBootException("参数为空");
        }
        WmsStorageLocations storageLocation = getById(id);
        if (storageLocation == null) {
            throw new JeecgBootException("储位不存在");
        }

        if (WarehouseDictEnum.STATUS_ACTIVE.getCode().equals(storageLocation.getStatus())) {
            throw new JeecgBootException("储位状态为“创建”或禁用时方可启用");
        }

        storageLocation.setStatus(WarehouseDictEnum.STATUS_ACTIVE.getCode());
        updateById(storageLocation);
    }

    @Override
    public void disable(String id) {
        if (StringUtils.isEmpty(id)) {
            throw new JeecgBootException("参数为空");
        }
        WmsStorageLocations storageLocation = getById(id);
        if (storageLocation == null) {
            throw new JeecgBootException("储位不存在");
        }

        if (!WarehouseDictEnum.STATUS_ACTIVE.getCode().equals(storageLocation.getStatus())) {
            throw new JeecgBootException("储位状态为“启用”时方可禁用");
        }

        storageLocation.setStatus(WarehouseDictEnum.STATUS_INACTIVE.getCode());
        updateById(storageLocation);
    }
}
