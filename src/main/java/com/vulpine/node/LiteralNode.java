package com.vulpine.node;

import java.math.BigDecimal;
import java.math.BigInteger;

import com.vulpine.Token;
import com.vulpine.TokenType;

public class LiteralNode implements Node {
    private Object value;
    private TypedefNode typedef;

    public LiteralNode(Object value) {
        this.typedef = new TypedefNode();
        setValue(value);
    }

    public LiteralNode(Token token) {
        this.typedef = new TypedefNode();
        setValue(token);
    }

    public LiteralNode(Object value, TypedefNode typedef) {
        this.typedef = (typedef != null) ? typedef : new TypedefNode();
        setValue(value);
    }

    public Object getValue() {
        return value;
    }

    public void setValue(Token token) {
        if (token == null) {
            this.value = null;
            return;
        }
        switch (token.type) {
            case LiteralInteger -> setValue(new BigInteger(token.lexeme));
            case LiteralFloating -> setValue(new BigDecimal(token.lexeme));
            case Str -> setValue(token.lexeme);
            default -> {
            }
        }
    }

    public void setValue(Object value) {
        this.value = value;
        switch (value) {
            case BigInteger bi -> applyIntegerType(bi, bi.signum() < 0);
            case Long l -> applyIntegerType(BigInteger.valueOf(l), l < 0);
            case Integer i -> applyIntegerType(BigInteger.valueOf(i), i < 0);
            case Short s -> applyIntegerType(BigInteger.valueOf(s), s < 0);
            case Byte b -> applyIntegerType(BigInteger.valueOf(b), b < 0);

            case BigDecimal bd -> applyFloatingType(bd);
            case Double d -> applyFloatingType(BigDecimal.valueOf(d));
            case Float f -> applyFloatingType(BigDecimal.valueOf(f));

            case Boolean ignored -> assignPrimitiveType(TokenType.T_w1, false);
            case Character ignored -> assignPrimitiveType(TokenType.T_w8, false);
            case String ignored -> assignPrimitiveType(TokenType.Str, false);
            case null, default -> {
            }
        }
    }

    public static int minIntegerBits(BigInteger value, boolean signed) {
        if (value == null || value.signum() == 0) {
            return signed ? 1 : 0;
        }
        if (!signed) {
            if (value.signum() < 0) {
                throw new IllegalArgumentException("Negative value cannot be unsigned: " + value);
            }
            return value.bitLength();
        }
        if (value.signum() > 0) {
            return value.bitLength() + 1;
        }
        return value.add(BigInteger.ONE).abs().bitLength() + 1;
    }

    public static TokenType smallestIntegerWidthType(BigInteger value, boolean signed) {
        int bits = minIntegerBits(value, signed);
        if (!signed && bits <= 1) return TokenType.T_w1;
        if (bits <= 8)   return TokenType.T_w8;
        if (bits <= 16)  return TokenType.T_w16;
        if (bits <= 32)  return TokenType.T_w32;
        if (bits <= 64)  return TokenType.T_w64;
        if (bits <= 128) return TokenType.T_w128;
        if (bits <= 256) return TokenType.T_w256;
        if (bits <= 512) return TokenType.T_w512;
        throw new IllegalArgumentException("Integer literal exceeds 512 bits: " + bits);
    }

    public static TokenType smallestFloatingWidthType(BigDecimal value) {
        if (value == null) {
            return TokenType.T_f64;
        }
        double asDouble = value.doubleValue();
        if (Double.isFinite(asDouble) && fitsInF16(asDouble)) {
            return TokenType.T_f16;
        }
        if (Double.isFinite(asDouble) && new BigDecimal(Double.toString(asDouble)).compareTo(BigDecimal.valueOf((float) asDouble)) == 0) {
            return TokenType.T_f32;
        }
        if (Double.isFinite(asDouble) && value.compareTo(BigDecimal.valueOf(asDouble)) == 0) {
            return TokenType.T_f64;
        }
        return TokenType.T_f80;
    }

    private static boolean fitsInF16(double val) {
        double abs = Math.abs(val);
        if (abs == 0.0) return true;
        int exp = Math.getExponent(abs);
        if (exp < -24 || exp > 15) return false;
        int shift = (exp < -14) ? (-14 - exp) : 0;
        double scaled = Math.scalb(abs, 10 - shift);
        return scaled == Math.rint(scaled);
    }

    private void applyIntegerType(BigInteger value, boolean signed) {
        TokenType width = smallestIntegerWidthType(value, signed);
        assignPrimitiveType(width, signed);
    }

    private void applyFloatingType(BigDecimal value) {
        TokenType width = smallestFloatingWidthType(value);
        assignPrimitiveType(width, true);
    }

    private void assignPrimitiveType(TokenType tokenType, boolean isSigned) {
        TypeNode typeNode = new TypeNode();
        typeNode.type = tokenType;
        typeNode.isSigned = isSigned;
        this.typedef.setTypeNode(typeNode);
    }

    public TypedefNode getTypedef() {
        return typedef;
    }

    public void setTypedef(TypedefNode typedef) {
        this.typedef = (typedef != null) ? typedef : new TypedefNode();
    }
}