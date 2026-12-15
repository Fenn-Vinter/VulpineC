package com.vulpine.node;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class TupleTypeNode {
    public List<TypedefNode> children;

    public TupleTypeNode() {
        children = new ArrayList<TypedefNode>();
    }

    public TupleTypeNode(List<TypedefNode> children) {
        this.children = children == null
                ? Collections.emptyList()
                : List.copyOf(children);
    }

    public boolean isVoid() {
        return children.isEmpty();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TupleTypeNode other)) return false;
        return Objects.equals(children, other.children);
    }

    @Override
    public int hashCode() {
        return Objects.hash(children);
    }
}