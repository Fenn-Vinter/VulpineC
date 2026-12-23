package com.vulpine.node;

public class AliasNode implements Node {
    public TypedefNode typedef;
    public String identifier;
    public Node defaultInitializerValue;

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
