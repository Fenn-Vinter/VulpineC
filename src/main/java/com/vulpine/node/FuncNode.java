package com.vulpine.node;

import java.util.ArrayList;
import java.util.List;

public class FuncNode implements Node{
    public String identifier;
    public TypedefNode type;
    public List<ParameterNode> parameters;
    public List<ParameterNode> templateParameters;
    public List<Node> body;
    public List<Node> signatures;

    public FuncNode(String identifier) {
        this.identifier = identifier;
        this.type = new TypedefNode();
        this.type.setTupleType(new TupleTypeNode());
        this.parameters = new ArrayList<ParameterNode>();
        this.body = new ArrayList<Node>();
        this.signatures = new ArrayList<>();
    }
    
    public FuncNode(String identifier, TypedefNode type, List<ParameterNode> signatures, List<Node> body) {
        this.identifier = identifier;
        this.type = type;
        this.parameters = parameters;
        this.body = body;
        this.signatures = new ArrayList<>();
    }
}
