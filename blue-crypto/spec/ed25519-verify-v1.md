# Crypto / Ed25519 verification version 1

This specification defines the exact native behavior of this package's
`Ed25519 Verify` export. Its BEX dependency is the exact protocol selected by the
package, not an ambient implementation. An implementation must preserve these
results, validation order and deterministic charges across cache state, replay
and restoration. It must not substitute an unversioned handler.

## Invocation and evaluation

The ordinary BEX `$intrinsic` form statically selects this exact type. Besides
that selector, the invocation has exactly three operands: `publicKey`, `message`
and `signature`. Each can be a BEX expression. BEX evaluates the operands using
its selected rules before invoking the native handler; all three resulting
values must be Text. This version permits no additional operands.

An unknown intrinsic type fails BEX compilation. A selected handler missing at
execution fails execution. Missing native support is never a successful `false`
result. Host admission must establish support from the template and its declared
exact package requirements before accepting a new document. This package does
not grant access, select an account or install a native capability.

## Bounded deterministic charges

BEX expression evaluation retains all of its ordinary charges. The following
charges are additional native charges on the same invocation meter. They are
fixed version-1 amounts, not a latency estimate or a CPU sandbox guarantee.

1. Charge **5,000** units on entry, before payload validation. Exhaustion fails
   normally before any later work.
2. Validate the exact operand shape and require Text values. Wrong shape,
   missing operands or non-Text values fail with an execution/type error after
   the entry charge only.
3. Encode `message` with the standard UTF-8 encoder, reporting malformed and
   unmappable input. The reference behavior uses a fixed buffer of **65,540
   bytes**. An implementation may use a smaller bounded buffer for provably
   short input only if it preserves exactly the reference bytes, outcomes and
   charges. Do not normalize Unicode or allocate an unbounded message-byte
   array. Let `n` be the number of bytes written by the reference behavior.
4. Apply the first matching case below, charging **1 unit per byte unit** before
   either the error or any key/signature processing:

| Encoder outcome | Byte units | Result |
| --- | ---: | --- |
| Output overflow, or `n > 65,536` | 65,537 | Oversize execution error |
| Malformed/unmappable input and `n <= 65,536` | `n + 1` | Unicode execution error |
| Valid input and `n <= 65,536` | `n` | Continue |

The maximum accepted UTF-8 message size is **65,536 bytes**. The reference buffer
is `MAX + 4`, sufficient to identify the first out-of-range UTF-8 code point without
unbounded encoding. Equivalent allocation choices cannot change `n`, overflow,
Unicode-error precedence or deterministic charges. Oversize takes precedence when the first row applies,
including when malformed input occurs after already exceeding the limit.
Unpaired UTF-16 surrogate input is malformed; replacement characters must not be
silently inserted. Semantic Text implementations that already reject such input
retain that ordinary earlier error.

Key and signature validation occurs only after valid-message byte charging.
Malformed cryptographic operands therefore do not bypass message charging.
Cryptography starts only after all preceding charges have succeeded. This
intrinsic never resets, detaches or enlarges the parent meter.

## Encodings and cryptographic result

`publicKey` is the canonical unpadded Base64URL encoding of exactly **32 raw
Ed25519 public-key bytes**: 43 ASCII characters. `signature` is the canonical
unpadded Base64URL encoding of exactly **64 raw signature bytes**: 86 ASCII
characters. Only the URL-safe alphabet is permitted. Padding, whitespace,
alternate alphabets, incorrect lengths and nonzero unused trailing bits are
not canonical. A maintained decoder followed by byte-count and canonical
re-encoding comparison is one conforming validation method.

The handler verifies ordinary Ed25519, not Ed25519ph or Ed25519ctx, over the
exact message bytes produced above. It returns a BEX Boolean:

- `true` when the canonical key and signature verify that exact message;
- `false` for well-typed malformed key/signature encodings, an invalid public
  key or signature, or a cryptographic mismatch.

The key and signature strings are already runtime values; their canonical
encoded lengths can be checked before decoding, so invalid long strings need
not allocate a large byte buffer. There is no charge based on provider timing,
key cache state or whether a proof happened to be valid.

The implementation must use maintained cryptographic libraries. Missing Ed25519
algorithm support, provider unavailability and implementation/provider faults
are execution failures, never `false`. An ordinary invalid key/signature result
is distinct from a provider or implementation fault. No network, filesystem,
clock, randomness, account authority or live document lookup is part of verification.

## Raw verification and account statements

The raw message `hello` can be verified without any account convention. A Core
account statement adapter can instead construct this application's message:

```text
blue.myos.account-statement/v1
<accountId>
<keyId>
<statementBlueId>
```

The line separators are part of that separate signer's convention. This
intrinsic neither creates this envelope nor interprets its fields. It receives
one explicit message Text. The document must compute the expected statement
from trusted state and permitted request fields, select the key bound to its
signer, and impose its own business and idempotency rules. A valid signature
alone grants no operation, account, payment or fulfilment authority.

## Retention

The historical `Common/Crypto Ed25519 Verify` definition and runtime behavior
are not widened or replaced. Any change to these rules, including encodings,
bounds, evaluation order, error classification or charges, requires a new exact
protocol/type publication and explicit native support. Disabling new admissions
must not remove the handlers required by already retained documents and snapshots.
