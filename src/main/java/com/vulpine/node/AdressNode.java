package com.vulpine.node;

public class AdressNode implements Node {
    public final Node target;
    public final int depth;
    public AdressNode(Node node, int depth) {
        this.target = node;
        this.depth = depth;
    }
}
