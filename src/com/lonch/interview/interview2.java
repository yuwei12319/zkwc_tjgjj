package com.lonch.interview;

/**
 * 朗致科技面试题2
 *yuw 2025-03-07
 * 设计一个算法，仅接受一个整形参数n，生成n层的满二又树注意:算法限定使用递归结构。
 * 这棵树上的每个节点都是你刚刚定义好的Node节点类型每个节点指向它的:父节点和左右孩子节点，每个节点上的值为nul.
 * 写完代码之后，自己写个main方法生成3层的满二叉树，打断点运行验证
 */
public class interview2 {
    public static Node generateFullBinaryTree(int n) {
        if (n < 1) {return null;}
        // 创建根节点（父节点为null）
        Node root = new Node(null);
        // 递归构建子树
        buildSubTree(root, 1, n);
        return root;
    }

    private static void buildSubTree(Node parentNode, int currentLevel, int targetLevel) {
        // 终止条件：达到目标层数时停止递归
        if (currentLevel >= targetLevel) {
            return;
        }
        // 创建左子节点并设置父关系
        parentNode.left = new Node(parentNode);
        // 创建右子节点并设置父关系
        parentNode.right = new Node(parentNode);
        // 递归构建左子树（层数+1）
        buildSubTree(parentNode.left, currentLevel + 1, targetLevel);
        // 递归构建右子树（层数+1）
        buildSubTree(parentNode.right, currentLevel + 1, targetLevel);
    }

    // 示例用法
    public static void main(String[] args) {
        Node tree = generateFullBinaryTree(3);
        printTree(tree, 0);
    }

    // 辅助方法：打印树结构（可选）
    private static void printTree(Node node, int level) {
        if (node == null) return;
        System.out.println("Level " + level + ": Node → Parent="
                + (node.parent != null ? "[Exists]" : "null"));
        printTree(node.left, level + 1);
        printTree(node.right, level + 1);
    }

    static class Node {
        Node parent;
        Node left;
        Node right;
        Object value = null; // 节点值为null
        // 构造方法，设置父节点
        Node(Node parent) {
            this.parent = parent;
        }
    }

}



