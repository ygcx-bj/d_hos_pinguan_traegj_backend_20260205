package com.trae.pinguan.service;

import com.trae.pinguan.domain.entity.DictionaryItem;
import com.trae.pinguan.repository.DictionaryItemRepository;
import com.trae.pinguan.web.dto.DictionaryItemRequest;
import com.trae.pinguan.web.dto.DictionaryItemUpdateRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class DictionaryService {
    
    private static final String METHOD_TYPE = "method";
    private static final String OTHER_CODE = "other";
    /** 运用手法的展示顺序（2026-10-13 客户指定）；未列出的排在其后，“其他”始终最后 */
    private static final List<String> METHOD_ORDER = Arrays.asList(
            "method_1",            // 品管圈-问题解决
            "qc_topic",            // 品管圈-课题达成
            "method_13",           // PDCA
            "focus_pdca",          // FOCUS-PDCA
            "method_6",            // 失效模式与效应分析
            "method_5",            // 根本原因分析
            "method_11",           // 六西格玛管理
            "method_9",            // QFD
            "ebm",                 // 循证医学
            "method_3",            // 专案改善
            "balanced_scorecard",  // 平衡计分卡
            "method_7",            // 标杆学习
            "5s",                  // 5S
            "method_10",           // 品质报告卡
            "trm",                 // TRM
            "method_15");          // 流程改造

    private final DictionaryItemRepository repository;
    
    /**
     * 根据类型获取字典项列表
     */
    public List<DictionaryItem> getByType(String type) {
        log.info("获取字典项，类型: {}", type);
        List<DictionaryItem> items = repository.findByTypeAndActiveTrue(type);
        if (!METHOD_TYPE.equals(type)) {
            return items;
        }
        return items.stream()
                .sorted(Comparator.comparingInt(item -> methodRank(item.getCode())))
                .collect(Collectors.toList());
    }

    private static int methodRank(String code) {
        if (OTHER_CODE.equals(code)) {
            return Integer.MAX_VALUE;
        }
        int index = METHOD_ORDER.indexOf(code);
        return index >= 0 ? index : METHOD_ORDER.size();
    }
    
    /**
     * 获取所有启用的字典项
     */
    public List<DictionaryItem> getAllActive() {
        log.info("获取所有启用的字典项");
        return repository.findByActiveTrue();
    }
    
    /**
     * 创建字典项
     */
    @Transactional
    public DictionaryItem create(DictionaryItemRequest request) {
        log.info("创建字典项: type={}, code={}", request.getType(), request.getCode());
        
        // 检查是否已存在
        DictionaryItem existing = repository.findByTypeAndCode(request.getType(), request.getCode());
        if (existing != null) {
            throw new IllegalArgumentException("字典项已存在: " + request.getType() + "." + request.getCode());
        }
        
        DictionaryItem item = DictionaryItem.builder()
                .type(request.getType())
                .code(request.getCode())
                .label(request.getLabel())
                .active(request.getActive() != null ? request.getActive() : true)
                .build();
        
        return repository.save(item);
    }
    
    /**
     * 更新字典项
     */
    @Transactional
    public DictionaryItem update(Long id, DictionaryItemUpdateRequest request) {
        log.info("更新字典项: id={}", id);
        
        DictionaryItem item = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("字典项不存在: " + id));
        
        if (request.getLabel() != null) {
            item.setLabel(request.getLabel());
        }
        if (request.getActive() != null) {
            item.setActive(request.getActive());
        }
        
        return repository.save(item);
    }
    
    /**
     * 删除字典项（逻辑删除）
     */
    @Transactional
    public void delete(Long id) {
        log.info("删除字典项: id={}", id);
        
        DictionaryItem item = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("字典项不存在: " + id));
        
        item.setActive(false);
        repository.save(item);
    }
}
