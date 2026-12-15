package com.vulpine.node;

import java.util.ArrayList;
import java.util.List;

public class TupleNode implements Node {
    public List<String> names;
    public List<Node> children;

    public TupleNode() {
        this.names = new ArrayList<>();
        this.children = new ArrayList<>();
    }

    public TupleNode(List<String> names, List<Node> children) {
        this.names = names != null ? new ArrayList<>(names) : new ArrayList<>();
        this.children = children != null ? new ArrayList<>(children) : new ArrayList<>();
    }
}