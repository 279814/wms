package org.jeecg.modules.wms.inventory.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.wms.goods.entity.WmsProducts;
import org.jeecg.modules.wms.goods.service.IWmsProductsService;
import org.jeecg.modules.wms.inventory.entity.WmsInventory;
import org.jeecg.modules.wms.inventory.entity.WmsInventoryTrans;
import org.jeecg.modules.wms.inventory.mapper.WmsInventoryTransMapper;
import org.jeecg.modules.wms.inventory.service.IWmsInventoryService;
import org.jeecg.modules.wms.inventory.service.IWmsInventoryTransService;
import org.jeecg.modules.wms.inventory.vo.WmsInventoryTransParam;
import org.jeecg.modules.wms.warehouse.entity.WmsStorageLocations;
import org.jeecg.modules.wms.warehouse.service.IWmsStorageLocationsService;
import org.jeecg.modules.wms.warehouse.service.IWmsStorageZonesService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WmsInventoryTransByReceiving extends ServiceImpl<WmsInventoryTransMapper, WmsInventoryTrans> implements IWmsInventoryTransService {

    @Autowired
    private IWmsInventoryService wmsInventoryService;

    //注入储位表service
    @Autowired
    private IWmsStorageLocationsService wmsStorageLocationsService;

    //注入储区service
    @Autowired
    private IWmsStorageZonesService wmsStorageZonesService;

    //注入商品service
    @Autowired
    private IWmsProductsService wmsProductsService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void transfer(WmsInventoryTransParam inventoryTransParam) {
        //非空判断，目标储位、商品id、执行数量,是否可售
        if(StrUtil.isEmpty(inventoryTransParam.getTargetLocationCode())
        || StrUtil.isEmpty(inventoryTransParam.getProductId())
        || inventoryTransParam.getExecQuantity()==null
        || StrUtil.isEmpty(inventoryTransParam.getIsSellable())){
            throw new JeecgBootException("目标储位、商品id、执行数量、是否可售不能为空");
        }
        //查询商品
        WmsProducts wmsProducts = wmsProductsService.getById(inventoryTransParam.getProductId());
        if(wmsProducts==null){
            throw new JeecgBootException("商品不存在");
        }
        //查询目标储位
        LambdaQueryWrapper<WmsStorageLocations> eq = new LambdaQueryWrapper<WmsStorageLocations>()
                .eq(WmsStorageLocations::getLocationCode, inventoryTransParam.getTargetLocationCode());
        WmsStorageLocations wmsStorageLocations = wmsStorageLocationsService.getOne(eq);
        if(wmsStorageLocations==null){
            throw new JeecgBootException("目标储位不存在");
        }
        String isSellable = inventoryTransParam.getIsSellable();
        //查询库存表
        WmsInventory wmsInventory = wmsInventoryService
                .getInventoryByUniqueKey(inventoryTransParam.getProductId(), inventoryTransParam.getTargetLocationCode(), inventoryTransParam.getBatchNumber());
        if(wmsInventory==null){
            //增加库存记录
            WmsInventory wmsInventorySave = new WmsInventory();
            BeanUtil.copyProperties(inventoryTransParam,wmsInventorySave);
            wmsInventorySave.setLocationCode(inventoryTransParam.getTargetLocationCode());
            wmsInventorySave.setStockQuantity(inventoryTransParam.getExecQuantity());
            wmsInventorySave.setAllocatedQuantity(0);
            wmsInventorySave.setIsSellable(isSellable);
            wmsInventorySave.setOwnerId(wmsProducts.getOwnerId());
            wmsInventorySave.setAvailableQuantity(isSellable.equals("1") ? inventoryTransParam.getExecQuantity() : 0);
            wmsInventorySave.setStockInTime(inventoryTransParam.getOperationTime());
            boolean save = wmsInventoryService.save(wmsInventorySave);
            if(!save){
                throw new JeecgBootException("库存记录保存失败");
            }
        } else {
            //存在库存记录
            LambdaUpdateWrapper<WmsInventory> wmsInventoryLambdaUpdateWrapper = new LambdaUpdateWrapper<WmsInventory>()
                    .eq(WmsInventory::getId, wmsInventory.getId())
                    .setSql("stock_quantity = stock_quantity + {0}", inventoryTransParam.getExecQuantity())
                    .setSql("available_quantity = available_quantity + {0}", isSellable.equals("1") ? inventoryTransParam.getExecQuantity() : 0);
            boolean update = wmsInventoryService.update(wmsInventoryLambdaUpdateWrapper);
            if(!update){
                throw new JeecgBootException("库存记录更新失败");
            }
        }
    }
}