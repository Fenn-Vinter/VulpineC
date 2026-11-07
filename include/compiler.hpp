#pragma once
#include "diagnostics.hpp"
#include <string_view>

class Compiler {
    std::string_view inputPath  {};
    std::string_view outputPath {};

    const char* const buildPath = "/build/";
    const char* const binPath = "/bin/";

    bool hasFailed = false;

    Diagnostics& diagnostics;
public:
    Compiler(
        Diagnostics& diagnostics,
        const std::string_view& inputPath,
        const std::string_view& outputPath
    );

    Compiler(Diagnostics& diagnostics) : diagnostics(diagnostics) {};
    ~Compiler() = default;

    auto compile()    -> int;    
    auto lexer()      -> void;
    auto parser()     -> void;
    auto resolver()   -> void;
    auto optimizer()  -> void;
    auto transpiler() -> void;

    auto isFailed() -> bool;
};