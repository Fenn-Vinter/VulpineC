package com.vulpine.node;

public class VariableNode implements Node {
    public TypedefNode type;
    public String identifier;
    public Node value;

    public VariableNode(TypedefNode type, String identifier, Node value) {
        this.type = type;
        this.identifier = identifier;
        this.value = value;
    }

    public VariableNode(TypedefNode type, String identifier) {
        this.type = type;
        this.identifier = identifier;
        this.value = null;
    }

    public VariableNode() {
        this.type = null;
        this.identifier = null;
        this.value = null;
    }
}
