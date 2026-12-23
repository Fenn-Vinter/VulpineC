package com.vulpine;

import java.util.HashMap;
import java.util.Map;

public enum TokenType {
    T_w1("w1"),
    T_w8("w8"),
    T_w16("w16"),
    T_w32("w32"),
    T_w64("w64"),
    T_w128("w128"),
    T_w256("w256"),
    T_w512("w512"),
    T_wildptr("wildptr"),

    T_f16("f16"),
    T_bf16("bf16"),
    T_f32("f32"),
    T_f64("f64"),
    T_f80("f80"),

    Type("type"),

    Signed("signed"),
    Unsigned("unsigned"),

    Decl_function("fn"),
    Decl_let("let"),
    Decl_const("const"),
    Decl_constexpr("constexpr"),
    Decl_project("project"),
    Decl_class("class"),
    Decl_struct("struct"),
    Decl_extern("extern"),

    Return("return"),

    PtrSymbol("@"),
    Caret("caret"),

    Unsafe("unsafe"),

    Export("export"),
    Import("import"),
    As("as"),

    Open_Bracket("["),
    Closed_Bracket("]"),

    Open_Brace("{"),
    Closed_Brace("}"),

    Open_Paren("("),
    Closed_Paren(")"),

    Assign("="),
    Add("+"),
    Sub("-"),
    Mul("*"),
    Div("/"),
    Mod("%"),

    AddAssign("+="),
    SubAssign("-="),
    MulAssign("*="),
    DivAssign("/="),
    ModAssign("%="),

    Equal("=="),
    NotEqual("!="),
    LessThan("<"),
    LessThanOrEqual("<="),
    GreaterThan(">"),
    GreaterThanOrEqual(">="),

    BitXor("#"),
    BitAnd("&"),
    BitOr("|"),
    And("&&"),
    Or("||"),
    Xor("##"),
    Not("!"),

    Dot("."),
    Comma(","),
    Colon(":"),
    Semicolon(";"),
    Apostrophe("'"),
    Ellipsis("..."),

    Undefined(null),
    Identifier(null),
    LiteralInteger(null),
    LiteralFloating(null),
    FreestandComment(null),
    DescriptiveComment(null),
    BlockComment(null),
    Str(null),
    ;

    boolean match(TokenType t) {
        return (this == t);
    }

    private final String value;

    private static final Map<String, TokenType> LOOKUP = new HashMap<>();

    static {
        for (TokenType type : TokenType.values()) {
            LOOKUP.put(type.getValue(), type);
        }
    }

    TokenType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static TokenType fromValue(String value) {
        return LOOKUP.get(value);
    }
}