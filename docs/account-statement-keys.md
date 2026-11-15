# Account statement key bindings and generic verification

The new MyOS Party version extends the unchanged Parties/Party and declares
`accountSigningKey: {keyId, publicKey}`. The two values are public Text. The
binding represents the account's separate stable Ed25519 statement key, not its
Reader key pair. Core fills every mapped Party of this version before computing
the initial document identity. Authoring may omit concrete values; supplied
values must match the authoritative account key. This version does not replace
a key already bound to a document and does not automatically sign documents.

The separate Language-only `account-statement-bootstrap` package supplies the
native binding type and [identified initialization rules](../account-statement-bootstrap/spec/public-binding-v1.md).
MyOS specializes that type and requires its protocol; Reseller explicitly
requires MyOS so its ordinary root propagates the bootstrap requirement. This
also covers new Party documents without a proof guard, independently of Crypto.

MyOS and its dependent Reseller publication have new versions. The original
archives are pinned under `retained/account-statement-pre-v1/`. Existing
Coordination, Contracts, BEX, Language and Parties publications are unchanged.
Actual publication/export identities and checksums come from `PACKAGES.json`
and each distribution manifest, not from labels in examples.

`Crypto/Ed25519 Verify` is a separate generic native capability. Its source
operands admit expressions and its handler requires evaluated Text. It verifies
raw message bytes; it neither constructs a Core account statement envelope nor
interprets Order, account, checkout or payment policy. The retained Common
verifier's Text-typed fields and exact identity are unchanged. The new
[versioned rules](../blue-crypto/spec/ed25519-verify-v1.md) specify encodings,
bounded work, deterministic gas and error behavior.

An ordinary template's package imports Crypto and declares
`executionRequires: [Crypto]`. The maintained builder carries the exact Crypto
protocol and BEX dependency through the package requirement graph. Core must
resolve that graph before admission and select a supported native runtime; an
archive installed without its handler is insufficient. Retained documents keep
their admitted runtime requirements across restart and after new admissions are
disabled. Bootstrap plan readers and native verifier support are separate
compatibility obligations.

This is package data and an explicit native contract, not a deployed runtime or
SDK release. Core qualification must prove the pre-identity binding, unsupported
admission rejection, verification charges/results, and retained execution using
these exact package and native identities. Business continues to own the agreed
application statement and its customer-only delivery.
