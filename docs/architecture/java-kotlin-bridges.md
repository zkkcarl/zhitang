# Java ↔ Kotlin Access / Bridge seams

**Status:** contributor rule. New `*Access.kt` / `*Bridge.kt` files need a reason that fits one of the cases below — not “Kotlin called from Java, so add a wrapper”.
**Measured:** 56 `*Access.kt` / `*Bridge.kt` files under `Common/src/{main,mobile,wear}` (2026-12-19). The count is a shrink-or-hold ratchet in `ArchitectureGateTests`.

## Why these exist

Much of the BLE / sensor / Activity surface is still Java (`MainActivity`, `Notify`, GATT callbacks). Newer domain logic is Kotlin. Two seam styles grew to cross that boundary without `Class.forName`:

| Suffix | Role | Example |
| --- | --- | --- |
| `*Access` | Registration / lookup seam. Java asks a stable `object` instead of reflecting a Kotlin file facade (`FooKt`). | `ComposeHostAccess` |
| `*Bridge` | Flavour or layer adapter. `src/main` talks to a phone-only or watch-only implementation registered at startup. | `JournalBridge`, `MobileHistoryRepositoryBridge` |

Plan §6 Q1 (registration seams) is the intended end state for the Access pattern. Bridges are the intended end state for category-P / category-S flavour splits in [`direction.md`](direction.md).

## When a new Access / Bridge is allowed

Add one **only** if at least one of these holds:

1. **Java must call into Kotlin** and a `@JvmStatic` on an `object` (or a single top-level `@JvmName`) is not enough — e.g. register/get lifecycle, nullable flavour host, or a multi-method façade Java already depends on.
2. **`src/main` must not import a phone- or watch-only type** (D2 package boundaries / T5.1). The Bridge lives in `main`; the implementation registers from `mobile` or `wear`.
3. **Replacing `Class.forName`** for a variant class. Prefer Access over a new reflective keep rule.

## When not to add one

- New code that is Kotlin end-to-end — call the type directly; no Access layer.
- A one-liner Java → Kotlin call — put `@JvmStatic` on the existing `object` / file, or move the call site to Kotlin.
- “Symmetry” with an existing Bridge for a feature that does not cross a language or flavour boundary.
- Pairing every `Foo.java` with `FooAccess.kt` by default. That is how the count grew to 56.

## Review checklist

- [ ] Name states the seam (`…Access` = lookup/registration, `…Bridge` = flavour/layer adapter).
- [ ] No new `Class.forName` in `src/main` (still gated by `ArchitectureGateTests`).
- [ ] If this replaces an older reflective or duplicate path, delete or shrink that path in the same PR.
- [ ] `ArchitectureGateTests.accessAndBridgeFilesDoNotGrow` still passes (ceiling only moves down).

## Related

- [`direction.md`](direction.md) §2.3 (metrics), §6 Q1 (registration seams)
- `ArchitectureGateTests` + `scripts/arch-metrics.sh`
