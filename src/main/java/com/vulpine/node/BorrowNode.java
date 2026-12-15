package com.vulpine.node;

public class BorrowNode implements Node {
    public final Node target;
    BorrowNode(Node target) {
        this.target = target;
    }
}
