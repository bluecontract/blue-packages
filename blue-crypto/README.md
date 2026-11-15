# Crypto

`Crypto/Ed25519 Verify` is a generic exact-type BEX intrinsic. It verifies a
detached Ed25519 signature against explicit public key and message operands.
The [versioned rules](spec/ed25519-verify-v1.md) define its deterministic bounds,
charges, canonical encodings and error behavior. Installing package data does
not install or select the native implementation.

The three fields accept BEX expressions, whose evaluated values must be Text.
The retained `Common/Crypto Ed25519 Verify` type has Text-typed source fields;
its exact identity and historical behavior are unchanged by this package.

## Ordinary package requirements

An authored package that uses this intrinsic imports its archive and declares
that import as an execution requirement:

```yaml
imports:
  Crypto:
    path: ../blue-crypto/dist/package.bluepkg
executionRequires: [Crypto]
```

The maintained package builder turns the prefix into the actual Crypto protocol
identity and its BEX requirement. A package with its own native protocol may also
name that import in `protocol.requires`. Core must resolve the ordinary template
and its exact dependency closure and reject unsupported requirements before
admission. A caller-supplied second capability list is not a substitute.

The expression body of `$intrinsic` selects the built `Crypto/Ed25519 Verify`
type statically and supplies `publicKey`, `message` and `signature`. For example,
`message` can be `{$concat: [hello, " world"]}` and `publicKey` can be read from
trusted document data. The native handler receives evaluated explicit values;
it does not discover accounts, resolve statements or read mutable external state.

## Application messages

A raw message such as `hello` has no account or document meaning. An account
statement adapter may separately construct the generic Core signer's envelope
from a domain, account ID, key ID and exact statement BlueId, then pass the
complete text as `message`. That application convention is not imposed by this
intrinsic. A document must reconstruct its expected protected statement and
choose its trusted bound key before checking a customer proof.

The [conformance data](conformance/ed25519-verify-v1.json) includes the public
empty-message Ed25519 vector from [RFC 8032](https://www.rfc-editor.org/rfc/rfc8032.html#section-7.1)
and parameterized boundary cases. It contains no private key. Native Core
qualification supplies the exact built type and actual implementation; this
package alone is not a native or production qualification.
