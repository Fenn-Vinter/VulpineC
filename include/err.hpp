#pragma once
#include <cstdint>

enum ErrorCode: uint32_t {
    MISSING_SRC = 0x404,
    INVALID_READ = 0x503
};