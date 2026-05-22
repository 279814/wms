package org.jeecg.modules.wms.inorder.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.util.DateUtils;
import org.jeecg.common.util.RedisUtil;
import org.jeecg.modules.wms.config.WarehouseDictEnum;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrderItems;
import org.jeecg.modules.wms.inorder.entity.WmsStockInOrders;
import org.jeecg.modules.wms.inorder.mapper.WmsStockInOrderItemsMapper;
import org.jeecg.modules.wms.inorder.mapper.WmsStockInOrdersMapper;
import org.jeecg.modules.wms.inorder.service.IWmsStockInOrderItemsService;
import org.jeecg.modules.wms.inorder.service.IWmsStockInOrdersService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @Description: 入库单主表
 * @Author: jeecg-boot
 * @Date:   2026-05-15
 * @Version: V1.0
 */
@Service
public class WmsStockInOrdersServiceImpl extends ServiceImpl<WmsStockInOrdersMapper, WmsStockInOrders> implements IWmsStockInOrdersService {

	@Autowired
	private WmsStockInOrdersMapper wmsStockInOrdersMapper;
	@Autowired
	private WmsStockInOrderItemsMapper wmsStockInOrderItemsMapper;
	@Autowired
	private IWmsStockInOrderItemsService wmsStockInOrderItemsService;

	@Autowired
	private IWmsStockInOrderItemsService stockInOrderItemsService;
	@Autowired
	private RedisUtil redisUtil;

	/**
	 * 添加入库单
	 */
	public void add(WmsStockInOrders wmsStockInOrders){
		//生成入库单号
		String orderNumber = generateOrderNumber();
		wmsStockInOrders.setOrderNumber(orderNumber);
		//默认状态为初始状态
		wmsStockInOrders.setStatus(WarehouseDictEnum.INBOUND_INITIAL.getCode());
		wmsStockInOrdersMapper.insert(wmsStockInOrders);
	}

	public String generateOrderNumber() {
		//当前8位时间戳(年月日), DateUtils.now()结果示例2001-11-11
		String time = DateUtils.now().substring(0, 10).replace("-", "");
		//key
		String key = "wms:asn_number"+time;
		long incr = redisUtil.incr(key, 1);
		if(incr == 1){
			//设置过期时间，设置24小时+10秒的目的是避免并发产生订单号重复
			redisUtil.expire(key, 24*60*60+10);
		}
		//将incr组成4位字符串
		String incrStr = String.format("%04d", incr);
		String orderNumber = "ASN"+time+incrStr;

		return orderNumber;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void saveMain(WmsStockInOrders wmsStockInOrders, List<WmsStockInOrderItems> wmsStockInOrderItemsList) {
		wmsStockInOrdersMapper.insert(wmsStockInOrders);
		if(wmsStockInOrderItemsList!=null && wmsStockInOrderItemsList.size()>0) {
			for(WmsStockInOrderItems entity:wmsStockInOrderItemsList) {
				//外键设置
				entity.setOrderId(wmsStockInOrders.getId());
				wmsStockInOrderItemsMapper.insert(entity);
			}
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void updateMain(WmsStockInOrders wmsStockInOrders,List<WmsStockInOrderItems> wmsStockInOrderItemsList) {
		//初始状态、审核失败状态可以修改
		if(!(WarehouseDictEnum.INBOUND_INITIAL.getCode().equals(wmsStockInOrders.getStatus())
				|| WarehouseDictEnum.INBOUND_REJECTED.getCode().equals(wmsStockInOrders.getStatus()))){
			throw new JeecgBootException("非初始状态、审核失败状态入库单不允许修改");
		}

		if(wmsStockInOrderItemsList==null || wmsStockInOrderItemsList.size()<=0){
			//抛出异常
			throw new JeecgBootException("请选择入库单明细");
		}
		//删除入库单明细数据
		wmsStockInOrderItemsMapper.deleteByMainId(wmsStockInOrders.getId());
		//对子表数据按商品分组,使用Stream流实现
		Map<String, List<WmsStockInOrderItems>> collect = wmsStockInOrderItemsList.stream().collect(Collectors.groupingBy(WmsStockInOrderItems::getProductId));
		//对List<WmsStockInOrderItems>进行合并
		List<WmsStockInOrderItems> mergeList = new ArrayList<>();
		collect.entrySet().stream().forEach(entry -> {
			List<WmsStockInOrderItems> value = entry.getValue();
			WmsStockInOrderItems merge = value.get(0);
			//明细的状态为初始状态
			merge.setStatus(WarehouseDictEnum.INBOUND_DETAIL_INITIAL.getCode());
			//入库单主表id
			merge.setOrderId(wmsStockInOrders.getId());
			if(value!=null && value.size()>1){
				merge.setExpectedQuantity(value.stream().mapToInt(WmsStockInOrderItems::getExpectedQuantity).sum());
				mergeList.add( merge);
			}else{
				mergeList.add(merge);
			}
		});

		int sum = mergeList.stream().mapToInt(WmsStockInOrderItems::getExpectedQuantity).sum();
		wmsStockInOrders.setTotalExpectedQuantity(sum);

		//添加子表数据
		boolean b = wmsStockInOrderItemsService.saveBatch(mergeList);
		if(!b){
			throw new JeecgBootException("保存入库单明细失败");
		}
		//更新入库单
		int i = wmsStockInOrdersMapper.updateById(wmsStockInOrders);
		if(i<=0){
			throw new JeecgBootException("更新入库单失败");
		}

	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void submitAudit(String id) {
		WmsStockInOrders stockInOrder = wmsStockInOrdersMapper.selectById(id);
		if(stockInOrder==null){
			throw new JeecgBootException("未找到对应数据");
		}
		if(!(WarehouseDictEnum.INBOUND_INITIAL.getCode().equals(stockInOrder.getStatus())
				|| WarehouseDictEnum.INBOUND_REJECTED.getCode().equals(stockInOrder.getStatus()))){
			throw new JeecgBootException("初始状态、审核失败状态入库单方可提交审核");
		}

		WmsStockInOrders update = new WmsStockInOrders();
		update.setId(id);
		update.setStatus(WarehouseDictEnum.INBOUND_SUBMIT_AUDIT.getCode());
		int i = wmsStockInOrdersMapper.updateById(update);
		if(i<=0){
			throw new JeecgBootException("提交审核失败");
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void audit(WmsStockInOrders wmsStockInOrders) {
		WmsStockInOrders stockInOrder = wmsStockInOrdersMapper.selectById(wmsStockInOrders.getId());
		if(stockInOrder==null){
			throw new JeecgBootException("未找到对应数据");
		}
		if(!WarehouseDictEnum.INBOUND_SUBMIT_AUDIT.getCode().equals(stockInOrder.getStatus())){
			throw new JeecgBootException("提交审核状态入库单方可审核");
		}

		if(WarehouseDictEnum.INBOUND_REJECTED.getCode().equals(wmsStockInOrders.getStatus())){
			WmsStockInOrders update = new WmsStockInOrders();
			update.setId(wmsStockInOrders.getId());
			update.setStatus(wmsStockInOrders.getStatus());
			int i = wmsStockInOrdersMapper.updateById(update);
			if(i<=0){
				throw new JeecgBootException("审核入库单失败");
			}
		}
		else {
			List<WmsStockInOrderItems> wmsStockInOrderItemsList = wmsStockInOrderItemsMapper.selectByMainId(wmsStockInOrders.getId());
			if(wmsStockInOrderItemsList==null || wmsStockInOrderItemsList.size()<=0){
				throw new JeecgBootException("入库单下必须有入库明细");
			}
			if(!(WarehouseDictEnum.INBOUND_APPROVED.getCode().equals(wmsStockInOrders.getStatus())
					|| WarehouseDictEnum.INBOUND_REJECTED.getCode().equals(wmsStockInOrders.getStatus()))){
				throw new JeecgBootException("请选择正确的审核结果");
			}

			WmsStockInOrders update = new WmsStockInOrders();
			update.setId(wmsStockInOrders.getId());
			update.setStatus(wmsStockInOrders.getStatus());
			int i = wmsStockInOrdersMapper.updateById(update);
			if(i<=0){
				throw new JeecgBootException("审核入库单失败");
			}
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void delMain(String id) {
		wmsStockInOrderItemsMapper.deleteByMainId(id);
		wmsStockInOrdersMapper.deleteById(id);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void delBatchMain(Collection<? extends Serializable> idList) {
		for(Serializable id:idList) {
			wmsStockInOrderItemsMapper.deleteByMainId(id.toString());
			wmsStockInOrdersMapper.deleteById(id);
		}
	}

	/**
	 * 更新收货完成状态
	 * @param stockInOrderId 入库单id
	 */
	@Override
	@Transactional(rollbackFor = Exception.class)
	public String updateReceivedStatus(String stockInOrderId) {
		WmsStockInOrders wmsStockInOrders = getById(stockInOrderId);
		if(wmsStockInOrders==null){
			throw new JeecgBootException("入库单不存在");
		}
		if(!(WarehouseDictEnum.INBOUND_RECEIVING.getCode().equals(wmsStockInOrders.getStatus()) ||
				WarehouseDictEnum.INBOUND_APPROVED.getCode().equals(wmsStockInOrders.getStatus()))){
			throw new JeecgBootException("非收货中、审核通过状态入库单不允许更新收货状态");
		}

		//根据入库单id查询入库单明细列表
		List<WmsStockInOrderItems> wmsStockInOrderItemsList = wmsStockInOrderItemsService.selectByMainId(stockInOrderId);
		if(CollectionUtil.isEmpty(wmsStockInOrderItemsList)){
			throw new JeecgBootException("入库单下没有入库明细");
		}
		int totalReceiveQuantity = wmsStockInOrderItemsList.stream().mapToInt(WmsStockInOrderItems::getReceivedQuantity).sum();
		int totalDefectiveQuantity = wmsStockInOrderItemsList.stream().mapToInt(WmsStockInOrderItems::getDefectiveQuantity).sum();
		boolean b = wmsStockInOrderItemsList.stream()
				.anyMatch(wmsStockInOrderItems -> !wmsStockInOrderItems.getStatus().equals(WarehouseDictEnum.INBOUND_DETAIL_RECEIVED.getCode()));

		String status = b ? WarehouseDictEnum.INBOUND_RECEIVING.getCode() : WarehouseDictEnum.INBOUND_RECEIVED.getCode();

		wmsStockInOrders.setTotalReceivedQuantity(totalReceiveQuantity);
		wmsStockInOrders.setTotalDefectiveQuantity(totalDefectiveQuantity);
		wmsStockInOrders.setStatus(status);
		boolean b1 = updateById(wmsStockInOrders);
		if(!b1){
			throw new JeecgBootException("更新入库单收货状态失败");
		}
		return status;
	}

	/**
	 *  更新上架完成状态
	 *  @param stockInOrderId 入库单id
	 * @return 更新后的入库单状态
	 */
	public String updatePutawayStatus(String stockInOrderId){
		//根据入库单id查询所有入库单明细的完成数量总和
		List<WmsStockInOrderItems> stockInOrderItems = stockInOrderItemsService.selectByMainId(stockInOrderId);
		//使用stream流汇总stockInOrderItems中完成数量总和
		int totalCompletedQuantity = stockInOrderItems.stream().mapToInt(WmsStockInOrderItems::getShelvedQuantity).sum();
		//将完成数量更新至入库单
		WmsStockInOrders stockInOrdersUpdate = getById(stockInOrderId);
		stockInOrdersUpdate.setTotalShelvedQuantity(totalCompletedQuantity);
		//入库单状态更新,入库单状态更新为上架完成
		String status = totalCompletedQuantity == stockInOrdersUpdate.getTotalReceivedQuantity()
				? WarehouseDictEnum.INBOUND_PUTAWAYED.getCode()
				: WarehouseDictEnum.INBOUND_PUTAWAYING.getCode();
		stockInOrdersUpdate.setStatus(status);

		boolean b = updateById(stockInOrdersUpdate);
		if(b){
			//返回入库单状态
			return status;
		}
		//异常
		throw new JeecgBootException("更新入库单上架完成状态失败");
	}

}
