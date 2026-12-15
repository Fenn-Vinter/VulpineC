package com.vulpine.node;

import java.util.Objects;

public class TypedefNode implements Node {
    TupleTypeNode tupleType;
    TypeNode typeNode;
    public boolean isConst;
    public boolean isConstexpr;

    public TypedefNode() {
        this.tupleType = null;
        this.typeNode = null;
        this.isConst = false;
        this.isConstexpr = false;
    }

    public TypedefNode(TupleTypeNode tupleType) {
        this.tupleType = tupleType;
        this.typeNode = null;
        this.isConst = false;
        this.isConstexpr = false;
    }

    public TypedefNode(TypeNode typeNode) {
        this.tupleType = null;
        this.typeNode = typeNode;
        this.isConst = false;
        this.isConstexpr = false;
    }

    public TupleTypeNode getTupleType() {
        return tupleType;
    }

    public TypeNode getTypeNode() {
        return typeNode;
    }

    public void setTupleType(TupleTypeNode tupleType) {
        this.tupleType = tupleType;
        this.typeNode = null;
    }

    public void setTypeNode(TypeNode typeNode) {
        this.typeNode = typeNode;
        this.tupleType = null;
    }

    public boolean isTupleType() {
        return tupleType != null;
    }

    public boolean isTypeNode() {
        return typeNode != null;
    }

    public boolean matchingType(TypeNode type) {
        return Objects.equals(this.typeNode, type);
    }

    public boolean matchingTupleType(TupleTypeNode tupleType) {
        return Objects.equals(this.tupleType, tupleType);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TypedefNode other)) return false;
        return isConst == other.isConst
                && isConstexpr == other.isConstexpr
                && Objects.equals(tupleType, other.tupleType)
                && Objects.equals(typeNode, other.typeNode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tupleType, typeNode, isConst, isConstexpr);
    }
}