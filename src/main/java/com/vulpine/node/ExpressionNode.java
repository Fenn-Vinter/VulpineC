package com.vulpine.node;

import com.vulpine.Token;
import com.vulpine.TokenType;

import java.util.List;

public class ExpressionNode implements Node {
    public Node lhs;
    public Token operator;
    public Node rhs;
    public TypedefNode typedef;

    public ExpressionNode(TypedefNode typedef, Node lhs, Token operator, Node rhs) {
        this.typedef = typedef;
        this.lhs = lhs;
        this.operator = operator;
        this.rhs = rhs;
    }

    public ExpressionNode(Node lhs, Token operator, Node rhs) {
        this.lhs = lhs;
        this.operator = operator;
        this.rhs = rhs;
        this.typedef = resolveTypedef(lhs);
    }

    private static TypedefNode resolveTypedef(Node lhs) {
        return switch (lhs) {
            case LiteralNode lit -> lit.getTypedef();
            case VariableNode var -> var.type;
            case CallNode call -> call.type;
            case TupleNode tuple -> {
                TypedefNode typedef = new TypedefNode();
                TupleTypeNode tupleType = new TupleTypeNode();

                for (Node child : tuple.children) {
                    switch (child) {
                        case LiteralNode literal -> tupleType.children.add(literal.getTypedef());
                        case VariableNode var -> tupleType.children.add(var.type);
                        case CallNode call -> tupleType.children.add(call.type);
                        default -> {}
                    }
                }

                typedef.setTupleType(tupleType);
                yield typedef;
            }
            case null, default -> new TypedefNode();
        };
    }

    public ExpressionNode(TypedefNode typedef, Node lhs) {
        this.typedef = typedef;
        this.lhs = lhs;
        this.operator = new Token();
        this.rhs = null;
    }

    public ExpressionNode(TypedefNode typedef) {
        this.typedef = typedef;
        this.lhs = null;
        this.operator = new Token();
        this.rhs = null;
    }

    public ExpressionNode() {
        this.typedef = new TypedefNode();
        this.lhs = null;
        this.operator = new Token();
        this.rhs = null;
    }
}