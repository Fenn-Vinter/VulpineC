package com.vulpine.node;
import java.util.ArrayList;
import java.util.List;

public class CallNode implements Node {
    public String identifier;
    public List<Node> args;
    public TypedefNode type;
    public List<Node> templateArgs; // Can be a type, literal, constant or constantExpression also via function calls

    public CallNode(TypedefNode type, String identifier) {
        this.type = type;
        this.identifier = identifier;
        this.args = new ArrayList<>();
        this.templateArgs = new ArrayList<>();
    }

    public CallNode() {
        this.type = null;
        this.identifier = null;
        this.args = new ArrayList<>();
        this.templateArgs = new ArrayList<>();
    }
}
