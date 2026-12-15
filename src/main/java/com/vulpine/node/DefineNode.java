package com.vulpine.node;

public class DefineNode {
    public String identifier;
    public Object value;
    public boolean isWeak;

    public DefineNode(String identifier, Object value, boolean isWeak) {
        this.identifier = identifier;
        this.value = value;
        this.isWeak = isWeak;
    }

    public DefineNode(String identifier, Object value) {
        this.identifier = identifier;
        this.value = value;
        this.isWeak = false;
    }

    public DefineNode(boolean isWeak) {
        this.identifier = "";
        this.value = new Object();
        this.isWeak = isWeak;
    }

    public DefineNode() {
        this.identifier = "";
        this.value = new Object();
        this.isWeak = false;
    }
};
