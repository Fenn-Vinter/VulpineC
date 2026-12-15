package com.vulpine.node;

import java.util.ArrayList;
import java.util.List;

public class InitializerListNode implements Node {
    List<Node> children;

    public InitializerListNode(List<Node> children) {
        this.children = children;
    }

    public InitializerListNode() {
        this.children = new ArrayList<>();
    }

    public boolean isEmpty() {
        return this.children.isEmpty();
    }
}
