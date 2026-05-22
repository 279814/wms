package org.jeecg.modules.wms.inorder.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.wms.config.WarehouseDictEnum;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrderItems;
import org.jeecg.modules.wms.inorder.mapper.WmsStockInOrderItemsMapper;
import org.jeecg.modules.wms.inorder.service.IWmsStockInOrderItemsService;
import org.jeecg.modules.wms.wmstask.entity.WmsTasksRecords;
import org.jeecg.modules.wms.wmstask.service.IWmsTasksRecordsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * @Description: 入库单明细
 * @Author: jeecg-boot
 * @Date:   2026-05-15
 * @Version: V1.0
 */
@Service
public class WmsStockInOrderItemsServiceImpl extends ServiceImpl<WmsStockInOrderItemsMapper, WmsStockInOrderItems> implements IWmsStockInOrderItemsService {
	
	@Autowired
	private WmsStockInOrderItemsMapper wmsStockInOrderItemsMapper;
	@Autowired
	private IWmsTasksRecordsService wmsTasksRecordsService;
	
	@Override
	public List<WmsStockInOrderItems> selectByMainId(String mainId) {
		return wmsStockInOrderItemsMapper.selectByMainId(mainId);
	}

	/**
	 * 更新收货完成状态
	 * @param stockInOrderItemId 入库单明细id
	 */
	@Override
	@Transactional(rollbackFor = Exception.class)
	public void updateReceivedStatus(String stockInOrderItemId) {
		//查询入库单明细
		WmsStockInOrderItems wmsStockInOrderItems = getById(stockInOrderItemId);
		if(wmsStockInOrderItems == null){
			throw  new JeecgBootException("入库单明细不存在");
		}
		//查询任务记录
		LambdaQueryWrapper<WmsTasksRecords> eq = new LambdaQueryWrapper<WmsTasksRecords>()
				.eq(WmsTasksRecords::getStockInOrderItemId, stockInOrderItemId);
		List<WmsTasksRecords> wmsTasksRecordsList = wmsTasksRecordsService.list(eq);
		if(CollectionUtil.isEmpty(wmsTasksRecordsList)){
			throw  new JeecgBootException("任务记录不存在");
		}
		int goodQuantity = wmsTasksRecordsList.stream()
				.filter(wmsTasksRecords -> wmsTasksRecords.getInventoryAttribute().equals(WarehouseDictEnum.INVENTORY_ATTRIBUTE_GOOD.getCode()))
				.mapToInt(WmsTasksRecords::getExecQuantity).sum();

		int badQuantity = wmsTasksRecordsList.stream()
				.filter(wmsTasksRecords -> wmsTasksRecords.getInventoryAttribute().equals(WarehouseDictEnum.INVENTORY_ATTRIBUTE_DEFECTIVE.getCode()))
				.mapToInt(WmsTasksRecords::getExecQuantity).sum();

		if(goodQuantity > 0){
			wmsStockInOrderItems.setReceivedQuantity(goodQuantity);
		}
		if(badQuantity > 0){
			wmsStockInOrderItems.setDefectiveQuantity(badQuantity);
		}
		if(wmsStockInOrderItems.getExpectedQuantity().equals(goodQuantity + badQuantity)){
			wmsStockInOrderItems.setStatus(WarehouseDictEnum.INBOUND_DETAIL_RECEIVED.getCode());
		}
		boolean b = updateById(wmsStockInOrderItems);
		if(!b){
			throw  new JeecgBootException("更新入库单明细失败");
		}
	}

	/**
	 * 更新上架完成状态
	 * @param stockInOrderItemId 入库单明细id
	 */
	public void updatePutawayStatus(String stockInOrderItemId){
		//将完成数量更新至入库单明细
		WmsStockInOrderItems stockInOrderItemUpdate = getById(stockInOrderItemId);
		//根据入库单明细id查询任务记录表中上架数量总和
		LambdaQueryWrapper<WmsTasksRecords> eq = new LambdaQueryWrapper<WmsTasksRecords>()
				.eq(WmsTasksRecords::getStockInOrderItemId, stockInOrderItemId)
				.eq(WmsTasksRecords::getTaskType, WarehouseDictEnum.TASK_TYPE_PUTAWAY.getCode());
		List<WmsTasksRecords> wmsTasksRecordsList = wmsTasksRecordsService.list(eq);
		int completedQuantity = wmsTasksRecordsList.stream().mapToInt(WmsTasksRecords::getExecQuantity).sum();
		stockInOrderItemUpdate.setShelvedQuantity(completedQuantity);
		//如果实际上架数量等于入库单明细的收货数量则更新入库单明细状态为上架完成
		if(stockInOrderItemUpdate.getReceivedQuantity().equals(stockInOrderItemUpdate.getShelvedQuantity())){
			stockInOrderItemUpdate.setStatus(WarehouseDictEnum.INBOUND_DETAIL_PUTAWAYED.getCode());//上架完成
		}

		updateById(stockInOrderItemUpdate);


	}
}
