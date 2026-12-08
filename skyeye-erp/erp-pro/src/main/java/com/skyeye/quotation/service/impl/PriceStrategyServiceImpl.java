package com.skyeye.quotation.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.skyeye.annotation.service.SkyeyeService;
import com.skyeye.base.business.service.impl.SkyeyeBusinessServiceImpl;
import com.skyeye.business.service.SkyeyeErpOrderItemService;
import com.skyeye.common.constans.CommonConstants;
import com.skyeye.common.entity.search.CommonPageInfo;
import com.skyeye.common.enumeration.CorrespondentEnterEnum;
import com.skyeye.common.enumeration.WhetherEnum;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;
import com.skyeye.common.util.CalculationUtil;
import com.skyeye.common.util.DateUtil;
import com.skyeye.common.util.mybatisplus.MybatisPlusUtil;
import com.skyeye.constants.ErpConstants;
import com.skyeye.crm.service.ICustomerService;
import com.skyeye.entity.ErpOrderItem;
import com.skyeye.exception.CustomException;
import com.skyeye.material.entity.MaterialNorms;
import com.skyeye.material.service.MaterialNormsService;
import com.skyeye.material.service.MaterialService;
import com.skyeye.quotation.classenum.PriceMode;
import com.skyeye.quotation.classenum.PriceSource;
import com.skyeye.quotation.classenum.PriceStrategyType;
import com.skyeye.quotation.dao.PriceStrategyDao;
import com.skyeye.quotation.entity.PriceStrategy;
import com.skyeye.quotation.entity.SuggestPriceQuery;
import com.skyeye.quotation.service.PriceStrategyService;
import com.skyeye.seal.dao.SalesOrderDao;
import com.skyeye.seal.entity.SalesOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@SkyeyeService(name = "价格策略", groupName = "销售模块")
public class PriceStrategyServiceImpl extends SkyeyeBusinessServiceImpl<PriceStrategyDao, PriceStrategy> implements PriceStrategyService {

    private static final String SALES_ORDER_KEY = "com.skyeye.seal.service.impl.SalesOrderServiceImpl";

    @Autowired
    private ICustomerService iCustomerService;

    @Autowired
    private MaterialService materialService;

    @Autowired
    private MaterialNormsService materialNormsService;

    @Autowired
    private SalesOrderDao salesOrderDao;

    @Autowired
    private SkyeyeErpOrderItemService skyeyeErpOrderItemService;

    @Override
    public QueryWrapper<PriceStrategy> getQueryWrapper(CommonPageInfo commonPageInfo) {
        QueryWrapper<PriceStrategy> wrapper = super.getQueryWrapper(commonPageInfo);
        if (StrUtil.isNotBlank(commonPageInfo.getHolderId())) {
            wrapper.eq(MybatisPlusUtil.toColumns(PriceStrategy::getHolderId), commonPageInfo.getHolderId());
        }
        if (StrUtil.isNotBlank(commonPageInfo.getType())) {
            wrapper.eq(MybatisPlusUtil.toColumns(PriceStrategy::getStrategyType), commonPageInfo.getType());
        }
        if (commonPageInfo.getEnabled() != null) {
            wrapper.eq(MybatisPlusUtil.toColumns(PriceStrategy::getEnabled), commonPageInfo.getEnabled());
        }
        return wrapper;
    }

    @Override
    public List<Map<String, Object>> queryPageDataList(InputObject inputObject) {
        List<Map<String, Object>> beans = super.queryPageDataList(inputObject);
        iCustomerService.setMationForMap(beans, "holderId", "holderMation");
        materialService.setMationForMap(beans, "materialId", "materialMation");
        return beans;
    }

    @Override
    public void validatorEntity(PriceStrategy entity) {
        if (PriceStrategyType.AGREEMENT.getKey().equals(entity.getStrategyType()) && StrUtil.isBlank(entity.getHolderId())) {
            throw new CustomException("客户协议价必须选择客户");
        }
        if (PriceStrategyType.LEVEL.getKey().equals(entity.getStrategyType()) && StrUtil.isBlank(entity.getHolderLevelId())) {
            throw new CustomException("客户等级价必须选择客户分类");
        }
        if (WhetherEnum.ENABLE_USING.getKey().equals(entity.getEnabled())) {
            QueryWrapper<PriceStrategy> wrapper = new QueryWrapper<>();
            wrapper.eq(MybatisPlusUtil.toColumns(PriceStrategy::getStrategyType), entity.getStrategyType());
            wrapper.eq(MybatisPlusUtil.toColumns(PriceStrategy::getEnabled), WhetherEnum.ENABLE_USING.getKey());
            wrapper.eq(MybatisPlusUtil.toColumns(PriceStrategy::getHolderId), StrUtil.blankToDefault(entity.getHolderId(), ""));
            wrapper.eq(MybatisPlusUtil.toColumns(PriceStrategy::getHolderLevelId), StrUtil.blankToDefault(entity.getHolderLevelId(), ""));
            wrapper.eq(MybatisPlusUtil.toColumns(PriceStrategy::getMaterialId), StrUtil.blankToDefault(entity.getMaterialId(), ""));
            wrapper.eq(MybatisPlusUtil.toColumns(PriceStrategy::getNormsId), StrUtil.blankToDefault(entity.getNormsId(), ""));
            if (StrUtil.isNotBlank(entity.getId())) {
                wrapper.ne(CommonConstants.ID, entity.getId());
            }
            if (count(wrapper) > 0) {
                throw new CustomException("同一客户和商品已有一条生效策略");
            }
        }
    }

    @Override
    public void createPrepose(PriceStrategy entity) {
        fillDefault(entity);
    }

    @Override
    public void updatePrepose(PriceStrategy entity) {
        fillDefault(entity);
    }

    @Override
    public void calcSuggestPrice(InputObject inputObject, OutputObject outputObject) {
        SuggestPriceQuery query = inputObject.getParams(SuggestPriceQuery.class);
        Map<String, Object> result = calcSuggestPrice(query.getHolderId(), query.getMaterialId(), query.getNormsId());
        outputObject.setBean(result);
        outputObject.settotal(1);
    }

    @Override
    public Map<String, Object> calcSuggestPrice(String holderId, String materialId, String normsId) {
        MaterialNorms norms = StrUtil.isBlank(normsId) ? null : materialNormsService.selectById(normsId);
        String retail = retailPrice(norms);
        String lowPrice = norms == null ? "0" : StrUtil.blankToDefault(norms.getLowPrice(), "0");
        Map<String, Object> result = baseResult(retail, lowPrice);

        PriceStrategy agreement = match(listEnabled(PriceStrategyType.AGREEMENT.getKey(), holderId, null), materialId, normsId);
        if (agreement != null) {
            return fill(result, applyMode(agreement, retail), PriceSource.AGREEMENT);
        }
        String levelId = customerLevelId(holderId);
        if (StrUtil.isNotBlank(levelId)) {
            PriceStrategy level = match(listEnabled(PriceStrategyType.LEVEL.getKey(), null, levelId), materialId, normsId);
            if (level != null) {
                return fill(result, applyMode(level, retail), PriceSource.LEVEL);
            }
        }
        String recent = recentDealPrice(holderId, materialId, normsId);
        if (StrUtil.isNotBlank(recent)) {
            return fill(result, recent, PriceSource.RECENT);
        }
        return fill(result, retail, PriceSource.RETAIL);
    }

    private void fillDefault(PriceStrategy entity) {
        if (StrUtil.isBlank(entity.getHolderKey()) && StrUtil.isNotBlank(entity.getHolderId())) {
            entity.setHolderKey(CorrespondentEnterEnum.CUSTOM.getKey());
        }
        if (entity.getPriceMode() == null) {
            entity.setPriceMode(PriceMode.FIXED.getKey());
        }
        if (entity.getEnabled() == null) {
            entity.setEnabled(WhetherEnum.ENABLE_USING.getKey());
        }
        entity.setHolderId(StrUtil.blankToDefault(entity.getHolderId(), ""));
        entity.setHolderLevelId(StrUtil.blankToDefault(entity.getHolderLevelId(), ""));
        entity.setMaterialId(StrUtil.blankToDefault(entity.getMaterialId(), ""));
        entity.setNormsId(StrUtil.blankToDefault(entity.getNormsId(), ""));
    }

    private List<PriceStrategy> listEnabled(Integer type, String holderId, String levelId) {
        QueryWrapper<PriceStrategy> wrapper = new QueryWrapper<>();
        wrapper.eq(MybatisPlusUtil.toColumns(PriceStrategy::getStrategyType), type);
        wrapper.eq(MybatisPlusUtil.toColumns(PriceStrategy::getEnabled), WhetherEnum.ENABLE_USING.getKey());
        if (holderId != null) {
            wrapper.eq(MybatisPlusUtil.toColumns(PriceStrategy::getHolderId), holderId);
        }
        if (levelId != null) {
            wrapper.eq(MybatisPlusUtil.toColumns(PriceStrategy::getHolderLevelId), levelId);
        }
        return list(wrapper).stream().filter(this::inDate).collect(Collectors.toList());
    }

    private boolean inDate(PriceStrategy strategy) {
        String today = DateUtil.getYmdTimeAndToString();
        String start = datePart(strategy.getStartDate());
        String end = datePart(strategy.getEndDate());
        if (StrUtil.isNotBlank(start) && start.compareTo(today) > 0) {
            return false;
        }
        return StrUtil.isBlank(end) || end.compareTo(today) >= 0;
    }

    private String datePart(String value) {
        if (StrUtil.isBlank(value)) {
            return "";
        }
        return value.length() >= 10 ? value.substring(0, 10) : value;
    }

    private PriceStrategy match(List<PriceStrategy> list, String materialId, String normsId) {
        PriceStrategy best = null;
        int bestScore = -1;
        for (PriceStrategy strategy : list) {
            int score = specificity(strategy, materialId, normsId);
            if (score > bestScore) {
                best = strategy;
                bestScore = score;
            }
        }
        return bestScore < 0 ? null : best;
    }

    private int specificity(PriceStrategy strategy, String materialId, String normsId) {
        if (StrUtil.isNotBlank(strategy.getNormsId())) {
            return StrUtil.equals(strategy.getNormsId(), normsId) ? 3 : -1;
        }
        if (StrUtil.isNotBlank(strategy.getMaterialId())) {
            return StrUtil.equals(strategy.getMaterialId(), materialId) ? 2 : -1;
        }
        return 1;
    }

    private String applyMode(PriceStrategy strategy, String retail) {
        if (PriceMode.RATE.getKey().equals(strategy.getPriceMode())) {
            String rate = CalculationUtil.divide(StrUtil.blankToDefault(strategy.getPrice(), "100"), "100", ErpConstants.NUM_AFTER_DOT);
            return CalculationUtil.multiply(StrUtil.blankToDefault(retail, "0"), rate, ErpConstants.NUM_AFTER_DOT);
        }
        return StrUtil.blankToDefault(strategy.getPrice(), "0");
    }

    private String customerLevelId(String holderId) {
        if (StrUtil.isBlank(holderId)) {
            return "";
        }
        Map<String, Object> customer = iCustomerService.queryDataMationById(holderId);
        if (CollectionUtil.isEmpty(customer) || customer.get("typeId") == null) {
            return "";
        }
        return customer.get("typeId").toString();
    }

    private String recentDealPrice(String holderId, String materialId, String normsId) {
        if (StrUtil.isBlank(holderId)) {
            return "";
        }
        QueryWrapper<SalesOrder> wrapper = new QueryWrapper<>();
        wrapper.eq(MybatisPlusUtil.toColumns(SalesOrder::getHolderId), holderId);
        wrapper.eq(MybatisPlusUtil.toColumns(SalesOrder::getIdKey), SALES_ORDER_KEY);
        wrapper.orderByDesc(MybatisPlusUtil.toColumns(SalesOrder::getCreateTime));
        wrapper.last("limit 20");
        List<SalesOrder> orders = salesOrderDao.selectList(wrapper);
        if (CollectionUtil.isEmpty(orders)) {
            return "";
        }
        List<String> ids = orders.stream().map(SalesOrder::getId).collect(Collectors.toList());
        List<ErpOrderItem> items = skyeyeErpOrderItemService.queryErpOrderItemByPIds(ids);
        Map<String, List<ErpOrderItem>> itemMap = items.stream().collect(Collectors.groupingBy(ErpOrderItem::getParentId));
        for (SalesOrder order : orders) {
            List<ErpOrderItem> orderItems = itemMap.get(order.getId());
            if (CollectionUtil.isEmpty(orderItems)) {
                continue;
            }
            for (ErpOrderItem item : orderItems) {
                boolean hit = StrUtil.isNotBlank(normsId) ? StrUtil.equals(normsId, item.getNormsId()) : StrUtil.equals(materialId, item.getMaterialId());
                if (hit && StrUtil.isNotBlank(item.getUnitPrice())) {
                    return item.getUnitPrice();
                }
            }
        }
        return "";
    }

    private String retailPrice(MaterialNorms norms) {
        if (norms == null) {
            return "0";
        }
        if (StrUtil.isNotBlank(norms.getRetailPrice())) {
            return norms.getRetailPrice();
        }
        return StrUtil.blankToDefault(norms.getSalePrice(), "0");
    }

    private Map<String, Object> baseResult(String retail, String lowPrice) {
        Map<String, Object> result = new HashMap<>();
        result.put("retailPrice", retail);
        result.put("lowPrice", lowPrice);
        return result;
    }

    private Map<String, Object> fill(Map<String, Object> result, String price, PriceSource source) {
        result.put("price", StrUtil.blankToDefault(price, "0"));
        result.put("priceSource", source.getKey());
        result.put("priceSourceName", source.getValue());
        return result;
    }
}
