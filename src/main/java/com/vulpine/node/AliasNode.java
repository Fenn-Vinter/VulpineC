package com.vulpine.node;

public class AliasNode implements Node {
    TypedefNode typedef;
    String identifier;
    Node defaultInitializerValue;

    public AliasNode(TypedefNode typedef, String identifier) {
        this.typedef = typedef;
        this.identifier = identifier;
        this.defaultInitializerValue = new LiteralNode(0);
    }

    public AliasNode() {
        this.typedef = null;
        this.identifier = null;
        this.defaultInitializerValue = new LiteralNode(0);
    }
}
