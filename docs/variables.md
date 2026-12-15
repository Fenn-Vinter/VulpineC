# **Declerative syntax**

## Decleration:

\<binder\> \<identifier\> \[ : \<pointer-chain\> \<base-type\> \] \[ = \<expression\> \] ;

### Binders

| keyword | mutable | Evaluation time |
| -------- | -------- | -------- |
| `let` | Yes | Runtime |
| `const` | No | Runtime/Compile-time |
| `constexpr` | No | Compile-time |

