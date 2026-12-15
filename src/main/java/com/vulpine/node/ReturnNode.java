package com.vulpine.node;

public class ReturnNode implements Node {
    public final Node value;
    public ReturnNode(Node value) {
        this.value = value;
    }
}
