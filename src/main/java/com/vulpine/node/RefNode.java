package com.vulpine.node;

public class RefNode implements Node {
    public String identifier;
    public RefNode(String identifier) {
        this.identifier = identifier;
    }

    public RefNode() {
        this.identifier = "";
    }
}
