package com.vulpine.node;

import com.vulpine.TokenType;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class TypeNode implements Node {
    public TokenType type;
    public boolean isSigned;
    public List<Boolean> ptrList; // false = mut, true = const, list entry = ptrDepth. const only affects pointee within the List

    public TypeNode() {
        this.type = TokenType.Undefined;
        this.isSigned = true;
        this.ptrList = new ArrayList<Boolean>();
    }

    public TypeNode(TokenType type, boolean isSigned, List<Boolean> ptrList) {
        this.type = type;
        this.isSigned = isSigned;
        this.ptrList = ptrList != null ? new ArrayList<Boolean>(ptrList) : new ArrayList<Boolean>();
    }

    public int pointerDepth() {
        return ptrList.size();
    }

    public boolean isPointer() {
        return !ptrList.isEmpty();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TypeNode other)) return false;
        return isSigned == other.isSigned
                && type == other.type
                && Objects.equals(ptrList, other.ptrList);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, isSigned, ptrList);
    }
}