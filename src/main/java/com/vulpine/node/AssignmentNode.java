package com.vulpine.node;

public class AssignmentNode implements Node {
    public Node dest;
    public Node value;

    public AssignmentNode() {}

    public AssignmentNode(Node dest, Node value) {
        this.dest = dest;
        this.value = value;
    }
}