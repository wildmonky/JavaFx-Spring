package com.zhuofan.validator.spring.utils;

import com.zhuofan.validator.spring.model.TreeNode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class TreeNodeUtils {

    /**
     * 从树中提取出节点
     *
     * @param <T> 参数化类型
     * @param tree 树
     * @return 节点
     */
    public static <T> List<T> extractNodeFromTree(TreeNode<T> tree) {
        if (tree == null) {
            return Collections.emptyList();
        }

        List<T> re = new ArrayList<>();
        T self = tree.getSelf();
        if (self != null) {
            re.add(self);
        }

        List<TreeNode<T>> children = Optional.ofNullable(tree.getChildren()).orElseGet(Collections::emptyList);
        for (TreeNode<T> child : children) {
            re.addAll(extractNodeFromTree(child));
        }

        return re;
    }

}
