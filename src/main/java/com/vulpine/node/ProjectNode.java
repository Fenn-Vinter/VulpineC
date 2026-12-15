package com.vulpine.node;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class ProjectNode implements Node {
    private String getOS() {
        String rawOS = System.getProperty("os.name");
        if (rawOS == null) return "unknown";

        String os = rawOS.toLowerCase(Locale.ROOT);

        if (os.contains("win")) {
            return "Windows";
        } else if (os.contains("mac") || os.contains("darwin")) {
            return "macOS";
        } else if (os.contains("nux")) {
            return "Linux";
        } else if (os.contains("nix") || os.contains("aix")) {
            return "Unix";
        } else if (os.contains("sunos") || os.contains("solaris")) {
            return "Solaris";
        }

        return rawOS;
    }

    private short getBitSize() {
        String dataModel = System.getProperty("sun.arch.data.model");
        if ("64".equals(dataModel)) {
            return 64;
        }

        if (System.getenv("ProgramFiles(x86)") != null) {
            return 64;
        }

        String rawArch = System.getProperty("os.arch");
        if (rawArch != null) {
            String arch = rawArch.toLowerCase(Locale.ROOT);
            if (arch.contains("64")) {
                return 64;
            } else if (arch.contains("86") || arch.contains("32") || arch.contains("arm")) {
                return 32;
            }
        }

        return 64;
    }

    public enum Edition {
        V0_1("0.1"),
        ;

        private final String value;

        Edition(String value) {
            this.value = value;
        }

        public String getValue() {
            return value;
        }

        public static Edition getLatest() {
            Edition[] allEditions = values();
            if (allEditions.length == 0) {
                throw new IllegalStateException("No language editions defined.");
            }
            return allEditions[allEditions.length - 1];
        }

        public static Edition fromString(String text) {
            if (text == null || text.equalsIgnoreCase("latest")) {
                return getLatest();
            }

            for (Edition edition : values()) {
                if (edition.value.equalsIgnoreCase(text)) {
                    return edition;
                }
            }

            throw new IllegalArgumentException("Unknown or unsupported language edition: '" + text + "'");
        }
    }

    public String projectName;
    public Edition edition;
    public String entryFunction;
    public String extension;
    public boolean emitExtension;
    public Short bitsize;
    public String linker;
    public List<String> libs;
    public List<String> includes;
    public List<DefineNode> defines;
    public String preCMD;
    public String postCMD;

    public ProjectNode(String projectName) {
        this.projectName = projectName;
        this.edition = Edition.getLatest();
        this.entryFunction = "main";

        String os = getOS().toLowerCase(Locale.ROOT);
        this.extension = switch (os) {
            case "windows" -> "exe";
            case "linux" -> "bin";
            case "macos" -> "app";
            case "solaris" -> "bin";
            case "alopexos" -> "vxe";
            default -> "vxe";
        };

        this.emitExtension = switch (os) {
            case "windows", "macos" -> true;
            default -> false;
        };

        this.bitsize = getBitSize();

        this.linker = "";
        this.libs = new ArrayList<>();
        this.includes = new ArrayList<>();

        String arch = Objects.requireNonNullElse(System.getProperty("os.arch"), "unknown");

        this.defines = new ArrayList<>(List.of(
            new DefineNode("OS", os, true),
            new DefineNode("BITSIZE", bitsize, true),
            new DefineNode("ARCH", arch, true),

            new DefineNode("Entry", "main", true),

            // Language rules
            new DefineNode("CStyle", false, true),
            new DefineNode("EnforcePresent", false, true),
            new DefineNode("EnforceBorrow", false, true),
            new DefineNode("AllowUnsafe", true, true),
            new DefineNode("StrictCast", true, true),
            new DefineNode("AllowExtern", true, true),
            new DefineNode("AllowPolyglot", true, true),
            new DefineNode("ForbidComments", false, true),
            new DefineNode("ForbidFreestandingComments", false, true)
        ));

        this.preCMD  = "";
        this.postCMD = "";
    }
}
