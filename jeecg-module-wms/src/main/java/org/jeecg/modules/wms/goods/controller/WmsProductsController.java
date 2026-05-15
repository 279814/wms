package org.jeecg.modules.wms.goods.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.base.controller.JeecgController;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.common.util.oConvertUtils;
import org.jeecg.modules.wms.goods.entity.WmsCargoOwners;
import org.jeecg.modules.wms.goods.entity.WmsProductBrand;
import org.jeecg.modules.wms.goods.entity.WmsProductCategories;
import org.jeecg.modules.wms.goods.entity.WmsProducts;
import org.jeecg.modules.wms.goods.service.IWmsCargoOwnersService;
import org.jeecg.modules.wms.goods.service.IWmsProductBrandService;
import org.jeecg.modules.wms.goods.service.IWmsProductCategoriesService;
import org.jeecg.modules.wms.goods.service.IWmsProductsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

 /**
 * @Description: 商品信息表
 * @Author: jeecg-boot
 * @Date:   2026-05-14
 * @Version: V1.0
 */
@Tag(name="商品信息表")
@RestController
@RequestMapping("/goods/wmsProducts")
@Slf4j
public class WmsProductsController extends JeecgController<WmsProducts, IWmsProductsService> {
	@Autowired
	private IWmsProductsService wmsProductsService;
	@Autowired
	private IWmsCargoOwnersService wmsCargoOwnersService;
	@Autowired
	private IWmsProductBrandService wmsProductBrandService;
	@Autowired
	private IWmsProductCategoriesService wmsProductCategoriesService;
	
	/**
	 * 分页列表查询
	 *
	 * @param wmsProducts
	 * @param pageNo
	 * @param pageSize
	 * @param req
	 * @return
	 */
	//@AutoLog(value = "商品信息表-分页列表查询")
	@Operation(summary="商品信息表-分页列表查询")
	@GetMapping(value = "/list")
	public Result<IPage<WmsProducts>> queryPageList(WmsProducts wmsProducts,
								   @RequestParam(name="pageNo", defaultValue="1") Integer pageNo,
								   @RequestParam(name="pageSize", defaultValue="10") Integer pageSize,
								   HttpServletRequest req) {
        QueryWrapper<WmsProducts> queryWrapper = QueryGenerator.initQueryWrapper(wmsProducts, req.getParameterMap());
		Page<WmsProducts> page = new Page<WmsProducts>(pageNo, pageSize);
		IPage<WmsProducts> pageList = wmsProductsService.page(page, queryWrapper);

		if(pageList.getRecords().size() <= 0){
			return Result.OK(pageList);
		}

		List<String> ownerIds = pageList.getRecords().stream()
				.map(WmsProducts::getOwnerId)
				.filter(oConvertUtils::isNotEmpty)
				.distinct()
				.collect(Collectors.toList());
		List<String> productBrandIds = pageList.getRecords().stream()
				.map(WmsProducts::getProductBrand)
				.filter(oConvertUtils::isNotEmpty)
				.distinct()
				.collect(Collectors.toList());
		List<String> categoryIds = pageList.getRecords().stream()
				.map(WmsProducts::getCategoryId)
				.filter(oConvertUtils::isNotEmpty)
				.distinct()
				.collect(Collectors.toList());

		List<WmsCargoOwners> cargoOwners = Collections.emptyList();
		if(!ownerIds.isEmpty()){
			BaseMapper<WmsCargoOwners> cargoOwnersMapper = wmsCargoOwnersService.getBaseMapper();
			cargoOwners = cargoOwnersMapper.selectByIds(ownerIds);
		}

		List<WmsProductBrand> productBrands = Collections.emptyList();
		if(!productBrandIds.isEmpty()){
			BaseMapper<WmsProductBrand> productBrandMapper = wmsProductBrandService.getBaseMapper();
			productBrands = productBrandMapper.selectByIds(productBrandIds);
		}

		List<WmsProductCategories> categories = Collections.emptyList();
		if(!categoryIds.isEmpty()){
			BaseMapper<WmsProductCategories> productCategoriesMapper = wmsProductCategoriesService.getBaseMapper();
			categories = productCategoriesMapper.selectByIds(categoryIds);
		}

		List<WmsCargoOwners> finalCargoOwners = cargoOwners;
		List<WmsProductBrand> finalProductBrands = productBrands;
		List<WmsProductCategories> finalCategories = categories;
		pageList.getRecords().forEach(item -> {
			WmsCargoOwners cargoOwner = finalCargoOwners.stream()
					.filter(owner -> owner.getId().equals(item.getOwnerId()))
					.findFirst().orElse(new WmsCargoOwners());
			item.setOwnerName(cargoOwner.getOwnerName());

			WmsProductBrand productBrand = finalProductBrands.stream()
					.filter(brand -> brand.getId().equals(item.getProductBrand()))
					.findFirst().orElse(new WmsProductBrand());
			item.setProductBrandName(productBrand.getName());

			WmsProductCategories productCategory = finalCategories.stream()
					.filter(category -> category.getId().equals(item.getCategoryId()))
					.findFirst().orElse(new WmsProductCategories());
			item.setCategoryName(productCategory.getCategoryName());
		});
		return Result.OK(pageList);
	}
	
	/**
	 *   添加
	 *
	 * @param wmsProducts
	 * @return
	 */
	@AutoLog(value = "商品信息表-添加")
	@Operation(summary="商品信息表-添加")
	@RequiresPermissions("goods:wms_products:add")
	@PostMapping(value = "/add")
	public Result<String> add(@RequestBody WmsProducts wmsProducts) {
		wmsProductsService.save(wmsProducts);
		return Result.OK("添加成功！");
	}
	
	/**
	 *  编辑
	 *
	 * @param wmsProducts
	 * @return
	 */
	@AutoLog(value = "商品信息表-编辑")
	@Operation(summary="商品信息表-编辑")
	@RequiresPermissions("goods:wms_products:edit")
	@RequestMapping(value = "/edit", method = {RequestMethod.PUT,RequestMethod.POST})
	public Result<String> edit(@RequestBody WmsProducts wmsProducts) {
		wmsProductsService.updateById(wmsProducts);
		return Result.OK("编辑成功!");
	}
	
	/**
	 *   通过id删除
	 *
	 * @param id
	 * @return
	 */
	@AutoLog(value = "商品信息表-通过id删除")
	@Operation(summary="商品信息表-通过id删除")
	@RequiresPermissions("goods:wms_products:delete")
	@DeleteMapping(value = "/delete")
	public Result<String> delete(@RequestParam(name="id",required=true) String id) {
		wmsProductsService.removeById(id);
		return Result.OK("删除成功!");
	}
	
	/**
	 *  批量删除
	 *
	 * @param ids
	 * @return
	 */
	@AutoLog(value = "商品信息表-批量删除")
	@Operation(summary="商品信息表-批量删除")
	@RequiresPermissions("goods:wms_products:deleteBatch")
	@DeleteMapping(value = "/deleteBatch")
	public Result<String> deleteBatch(@RequestParam(name="ids",required=true) String ids) {
		this.wmsProductsService.removeByIds(Arrays.asList(ids.split(",")));
		return Result.OK("批量删除成功!");
	}
	
	/**
	 * 通过id查询
	 *
	 * @param id
	 * @return
	 */
	//@AutoLog(value = "商品信息表-通过id查询")
	@Operation(summary="商品信息表-通过id查询")
	@GetMapping(value = "/queryById")
	public Result<WmsProducts> queryById(@RequestParam(name="id",required=true) String id) {
		WmsProducts wmsProducts = wmsProductsService.getById(id);
		if(wmsProducts==null) {
			return Result.error("未找到对应数据");
		}
		return Result.OK(wmsProducts);
	}

    /**
    * 导出excel
    *
    * @param request
    * @param wmsProducts
    */
    @RequiresPermissions("goods:wms_products:exportXls")
    @RequestMapping(value = "/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, WmsProducts wmsProducts) {
        return super.exportXls(request, wmsProducts, WmsProducts.class, "商品信息表");
    }

    /**
      * 通过excel导入数据
    *
    * @param request
    * @param response
    * @return
    */
    @RequiresPermissions("goods:wms_products:importExcel")
    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, WmsProducts.class);
    }

}
