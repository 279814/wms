//package org.jeecg.modules.wms.inorder.service.impl;
//
//import org.jeecg.common.exception.JeecgBootException;
//import org.jeecg.modules.wms.config.WarehouseDictEnum;
//import org.jeecg.modules.wms.inorder.entity.WmsStockInOrderItems;
//import org.jeecg.modules.wms.inorder.entity.WmsStockInOrders;
//import org.jeecg.modules.wms.inorder.mapper.WmsStockInOrderItemsMapper;
//import org.jeecg.modules.wms.inorder.mapper.WmsStockInOrdersMapper;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.Test;
//import org.springframework.test.util.ReflectionTestUtils;
//
//import java.util.List;
//
//import static org.junit.jupiter.api.Assertions.assertEquals;
//import static org.junit.jupiter.api.Assertions.assertThrows;
//import static org.mockito.ArgumentMatchers.any;
//import static org.mockito.Mockito.mock;
//import static org.mockito.Mockito.never;
//import static org.mockito.Mockito.verify;
//import static org.mockito.Mockito.when;
//
//class WmsStockInOrdersServiceImplTest {
//
//    private final WmsStockInOrdersMapper ordersMapper = mock(WmsStockInOrdersMapper.class);
//    private final WmsStockInOrderItemsMapper orderItemsMapper = mock(WmsStockInOrderItemsMapper.class);
//    private final WmsStockInOrdersServiceImpl service = new WmsStockInOrdersServiceImpl();
//
//    @BeforeEach
//    void setUp() {
//        ReflectionTestUtils.setField(service, "wmsStockInOrdersMapper", ordersMapper);
//        ReflectionTestUtils.setField(service, "wmsStockInOrderItemsMapper", orderItemsMapper);
//    }
//
//    @Test
//    void submitAuditShouldMoveInitialOrderToSubmitted() {
//        when(ordersMapper.selectById("order-1")).thenReturn(order("order-1", WarehouseDictEnum.INBOUND_INITIAL.getCode()));
//        when(ordersMapper.updateById(any(WmsStockInOrders.class))).thenReturn(1);
//
//        service.submitAudit("order-1");
//
//        verify(ordersMapper).updateById(statusUpdate("order-1", WarehouseDictEnum.INBOUND_SUBMIT_AUDIT.getCode()));
//    }
//
//    @Test
//    void submitAuditShouldRejectNonInitialOrRejectedOrder() {
//        when(ordersMapper.selectById("order-1")).thenReturn(order("order-1", WarehouseDictEnum.INBOUND_APPROVED.getCode()));
//
//        JeecgBootException exception = assertThrows(JeecgBootException.class, () -> service.submitAudit("order-1"));
//
//        assertEquals("初始状态、审核失败状态入库单方可提交审核", exception.getMessage());
//        verify(ordersMapper, never()).updateById(any(WmsStockInOrders.class));
//    }
//
//    @Test
//    void auditShouldApproveSubmittedOrderWithItems() {
//        when(ordersMapper.selectById("order-1")).thenReturn(order("order-1", WarehouseDictEnum.INBOUND_SUBMIT_AUDIT.getCode()));
//        when(orderItemsMapper.selectByMainId("order-1")).thenReturn(List.of(new WmsStockInOrderItems()));
//        when(ordersMapper.updateById(any(WmsStockInOrders.class))).thenReturn(1);
//
//        WmsStockInOrders audit = order("order-1", WarehouseDictEnum.INBOUND_APPROVED.getCode());
//        service.audit(audit);
//
//        verify(ordersMapper).updateById(statusUpdate("order-1", WarehouseDictEnum.INBOUND_APPROVED.getCode()));
//    }
//
//    @Test
//    void auditShouldRejectOrderWithoutItems() {
//        when(ordersMapper.selectById("order-1")).thenReturn(order("order-1", WarehouseDictEnum.INBOUND_SUBMIT_AUDIT.getCode()));
//        when(orderItemsMapper.selectByMainId("order-1")).thenReturn(List.of());
//
//        WmsStockInOrders audit = order("order-1", WarehouseDictEnum.INBOUND_APPROVED.getCode());
//        JeecgBootException exception = assertThrows(JeecgBootException.class, () -> service.audit(audit));
//
//        assertEquals("入库单下必须有入库明细", exception.getMessage());
//        verify(ordersMapper, never()).updateById(any(WmsStockInOrders.class));
//    }
//
//    private WmsStockInOrders order(String id, String status) {
//        WmsStockInOrders order = new WmsStockInOrders();
//        order.setId(id);
//        order.setStatus(status);
//        return order;
//    }
//
//    private WmsStockInOrders statusUpdate(String id, String status) {
//        WmsStockInOrders order = new WmsStockInOrders();
//        order.setId(id);
//        order.setStatus(status);
//        return org.mockito.ArgumentMatchers.refEq(order);
//    }
//}
