package com.vulpine.node;

public class ParameterNode implements Node {
    public String identifier;
    public TypedefNode type;
    public boolean borrowing;
    public Node defaultValue;
    public boolean isVariadic;

    public ParameterNode() {
        this.identifier = "";
        this.type = null;
        this.borrowing = true;
        this.defaultValue = null;
        this.isVariadic = false;
    }

    public ParameterNode(String identifier, TypedefNode type) {
        this.identifier = identifier;
        this.type = type;
        this.borrowing = true;
        this.defaultValue = null;
        this.isVariadic = false;
    }

    public ParameterNode(String identifier, TypedefNode type, Node defaultValue, boolean borrowing) {
        this.identifier = identifier;
        this.type = type;
        this.defaultValue = defaultValue;
        this.borrowing = borrowing;
        this.isVariadic = false;
    }
}