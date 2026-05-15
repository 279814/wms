package org.jeecg.modules.wms.goods.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.metadata.OrderItem;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletRequest;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.wms.goods.entity.WmsCargoOwners;
import org.jeecg.modules.wms.goods.entity.WmsProductBrand;
import org.jeecg.modules.wms.goods.entity.WmsProducts;
import org.jeecg.modules.wms.goods.service.IWmsCargoOwnersService;
import org.jeecg.modules.wms.goods.service.IWmsProductBrandService;
import org.jeecg.modules.wms.goods.service.IWmsProductsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WmsProductsControllerTest {

    private final WmsProductsController controller = new WmsProductsController();
    private final IWmsProductsService wmsProductsService = mock(IWmsProductsService.class);
    private final IWmsCargoOwnersService wmsCargoOwnersService = mock(IWmsCargoOwnersService.class);
    private final IWmsProductBrandService wmsProductBrandService = mock(IWmsProductBrandService.class);
    private final BaseMapper<WmsCargoOwners> cargoOwnersMapper = mock(BaseMapper.class);
    private final BaseMapper<WmsProductBrand> productBrandMapper = mock(BaseMapper.class);

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(controller, "wmsProductsService", wmsProductsService);
        ReflectionTestUtils.setField(controller, "wmsCargoOwnersService", wmsCargoOwnersService);
        ReflectionTestUtils.setField(controller, "wmsProductBrandService", wmsProductBrandService);
    }

    @Test
    void queryPageListShouldEnrichOwnerAndBrandNames() {
        WmsProducts product = new WmsProducts()
                .setOwnerId("owner-1")
                .setProductBrand("brand-1");
        Page<WmsProducts> page = new Page<>();
        page.setRecords(List.of(product));

        when(wmsProductsService.page(any(Page.class), any())).thenReturn(page);
        when(wmsCargoOwnersService.getBaseMapper()).thenReturn(cargoOwnersMapper);
        when(wmsProductBrandService.getBaseMapper()).thenReturn(productBrandMapper);
        when(cargoOwnersMapper.selectByIds(any())).thenReturn(List.of(new WmsCargoOwners().setId("owner-1").setOwnerName("货主A")));
        when(productBrandMapper.selectByIds(any())).thenReturn(List.of(new WmsProductBrand().setId("brand-1").setName("品牌A")));

        Result<IPage<WmsProducts>> result = controller.queryPageList(new WmsProducts(), 1, 10, request());

        assertNotNull(result.getResult());
        WmsProducts actual = result.getResult().getRecords().get(0);
        assertEquals("货主A", actual.getOwnerName());
        assertEquals("品牌A", actual.getProductBrandName());

        ArgumentCaptor<List> ownerIdsCaptor = ArgumentCaptor.forClass(List.class);
        verify(cargoOwnersMapper).selectByIds(ownerIdsCaptor.capture());
        assertEquals(List.of("owner-1"), ownerIdsCaptor.getValue());

        ArgumentCaptor<List> brandIdsCaptor = ArgumentCaptor.forClass(List.class);
        verify(productBrandMapper).selectByIds(brandIdsCaptor.capture());
        assertEquals(List.of("brand-1"), brandIdsCaptor.getValue());
    }

    @Test
    void queryPageListShouldReturnDirectlyWhenNoRecords() {
        Page<WmsProducts> page = new Page<>(1, 10);
        page.setRecords(Collections.emptyList());
        page.setOrders(List.of(OrderItem.asc("create_time")));

        when(wmsProductsService.page(any(Page.class), any())).thenReturn(page);

        Result<IPage<WmsProducts>> result = controller.queryPageList(new WmsProducts(), 1, 10, request());

        assertEquals(0, result.getResult().getRecords().size());
    }

    private HttpServletRequest request() {
        return new MockHttpServletRequest();
    }
}
