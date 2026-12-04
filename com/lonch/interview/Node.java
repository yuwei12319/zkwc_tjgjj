package com.lonch.interview;
//设计一个树节点类Node，有四个属性parent //指向父节点leftChild /指向左孩子节点rightChild /指向右孩子节点data
// 保存数据
//将所有属性的Getter和Setter生成出来，允许使用注解注意:此处语法限定用泛型表达，不写内部类
public class Node {
    private Parent parent;
    private Node data;

    public Parent getParent() {
        return parent;
    }

    public void setParent(Parent parent) {
        this.parent = parent;
    }

    public Node getData() {
        return data;
    }

    public void setData(Node data) {
        this.data = data;
    }

    public static void main(String[] args) {
        Node root = new Node();

        Parent parent = new Parent();
        LeftChild leftChild = new LeftChild();
        RightChild rightChild = new RightChild();

        parent.setLeftChild(leftChild);
        parent.setRightChild(rightChild);

        root.setParent(parent);



    }
}
