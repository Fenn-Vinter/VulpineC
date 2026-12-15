package com.vulpine.node;

public class DerefNode implements Node {
    public final Node target;
    public final int depth;
    public DerefNode(Node node, int depth) {
        this.target = node;
        this.depth = depth;
    }
}
