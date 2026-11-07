#pragma once

#include <cstddef>
#include <cstdint>
#include <format>
#include <fstream>
#include <string>
#include <string_view>
#include <unordered_map>
#include <filesystem>
#include <diagnostics.hpp>
#include <err.hpp>

constexpr size_t _PAGE_SIZE = 4096;

using Path = std::string;
using Data = std::string;

namespace fs = std::filesystem;

class SourceManager {
    uint32_t _max_files;
    Diagnostics* const _diagnostics;

    std::unordered_map<Path, Data> _files{};

    auto cacheFile(Path path) -> void {
        if (_files.contains(path)) { return; }
        
        if (!fs::exists(path) || !fs::is_regular_file(path)) {
            CompilerError err{};
            err.severity = Severity::CRITICAL;
            err.code = ErrorCode::MISSING_SRC;
            err.msg = std::format("file could not be found {}", path);
            err.extra_info = {
                "function->get_data",
                std::format("file->{}", path),
            };
            _diagnostics->report(err);
            return;
        }
            
        auto size = std::filesystem::file_size(path);
        std::string content(size, '\0');
        std::ifstream in(path);
        in.read(&content[0], size);

        _files.insert(path, std::move(content));
    }
public:
    ~SourceManager() = default;

    explicit SourceManager(Diagnostics* const diagnostics, size_t limit = 256)
        : _max_files(limit), _diagnostics(diagnostics)  {}

    auto get_data(Path path) -> const std::string* {
        cacheFile(path);

        return &_files.at(path);
    }

    auto get_word(Path path, uint32_t pos, uint32_t len) -> std::string_view {
        return std::string_view(&_files.at(path).at(pos), len);
    }
};
