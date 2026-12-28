package com.peach.initialize.impl.composite;

import org.springframework.context.ConfigurableApplicationContext;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Composite容器。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/16 16:27
 */
public class CompositeContainer<T>{

    private final Map<String, AbstractComposite<T>> allCompositeInterfaceMap = HashMap.newHashMap(0);


    /**
     * 初始化组合容器内的处理器。
     *
     * @param context 调用上下文
     */
    public void init(ConfigurableApplicationContext context){
        Map<String, AbstractComposite> compositeInterfaceMap = context.getBeansOfType(AbstractComposite.class);
        Map<String, List<AbstractComposite>> collect = compositeInterfaceMap.values().stream().collect(Collectors.groupingBy(AbstractComposite::type));
        collect.forEach((k,v) -> {
            AbstractComposite root = build(v);
            if (Objects.nonNull(root)) {
                allCompositeInterfaceMap.put(k, root);
            }
        });
    }

    /**
     * 执行初始化方法
     *
     * @param type 组件类型
     * @param param 参数
     */
    public void execute(String type,T param){
        AbstractComposite<T> a = Optional.ofNullable(allCompositeInterfaceMap.get(type))
                .orElseThrow(() -> new RuntimeException("No corresponding component type found"));
        a.allExecute(param);
    }

    /**
     * 构建组件树的辅助方法。
     *
     * @param groupedByTier 按层级组织的组件映射。
     * @param currentTier 当前处理的层级。
     */
    private static void buildTree(Map<Integer, Map<Integer, AbstractComposite>> groupedByTier, int currentTier) {
        Map<Integer, AbstractComposite> currentLevelComponents = groupedByTier.get(currentTier);
        Map<Integer, AbstractComposite> nextLevelComponents = groupedByTier.get(currentTier + 1);

        if (currentLevelComponents == null) {
            return;
        }

        if (nextLevelComponents != null) {
            for (AbstractComposite child : nextLevelComponents.values()) {
                Integer parentOrder = child.executeParentOrder();
                if (parentOrder == null || parentOrder == 0) {
                    continue;
                }
                AbstractComposite parent = currentLevelComponents.get(parentOrder);
                if (parent != null) {
                    parent.add(child);
                }
            }
        }
        buildTree(groupedByTier, currentTier + 1);
    }

    /**
     * 根据提供的组件集合构建组件树，并返回根节点。
     *
     * @param components 组件集合。
     * @return 根节点。
     */
    private static AbstractComposite build(Collection<AbstractComposite> components) {
        Map<Integer, Map<Integer, AbstractComposite>> groupedByTier = new TreeMap<>();

        for (AbstractComposite component : components) {
            groupedByTier.computeIfAbsent(component.executeTier(), k -> HashMap.newHashMap(16))
                    .put(component.executeOrder(), component);
        }

        Integer minTier = groupedByTier.keySet().stream().min(Integer::compare).orElse(null);
        if (minTier == null) {
            return null;
        }

        buildTree(groupedByTier, minTier);

        return groupedByTier.get(minTier).values().stream()
                .filter(c -> c.executeParentOrder() == null || c.executeParentOrder() == 0)
                .findFirst()
                .orElse(null);
    }
}
