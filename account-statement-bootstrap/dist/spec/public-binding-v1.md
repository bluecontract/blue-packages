# Account Statement Bootstrap / public binding version 1

This protocol defines host bootstrap initialization of a mapped Party's public
account statement key. Its exported binding type carries this native
specification metadata. The protocol requires Language only; it neither requires
nor installs an Ed25519 verification intrinsic or a business operation.

## Requirement and scope

A new MyOS Party declares `accountSigningKey` as a specialization of this
protocol's Account Statement Key type. Every mapped Party of that version,
including descendants, requires the selected host's support for these rules.
An ordinary document without a proof guard still requires the public binding.
An arbitrary property with the same name on unrelated data is not a request to
initialize an account key. Legacy Party versions remain under their original
bootstrap contract.

The host must resolve the ordinary source, effective type declarations and exact
package/protocol dependency graph before admitting a fresh bootstrap. The
binding type's native specification is also reachable through the new Party's
field definition. A consumer's missing or unsupported bootstrap capability must
not be hidden by a data-only generic Party ancestor. Explicit native selection
must satisfy this requirement; merely installing data or adding the separate
Crypto capability does not satisfy it.

Requirement resolution must preserve the exact selected package graph. An
arbitrary current namespace or latest package owner of an unchanged shared
export is not authority to add new requirements to an old document. Consuming
packages explicitly propagate this requirement through their ordinary
`executionRequires` declarations.

## Initialization before identity

The existing bootstrap process resolves and authorizes its participant mappings.
The signing account is the canonical account resolved by that process, not a
caller-selected replacement inferred from a supplied key. Existing caller,
principal, Party, channel and account-resolution checks remain in force.

For each mapped Party requiring this protocol, the host obtains or initializes
the account's separate stable Ed25519 statement-purpose key through its
maintained key-custody primitive. It must not reuse the account's Reader key
pair. The private material remains protected by the host and is never placed in
the document or returned as bootstrap binding data.

The concrete public binding contains two Text values:

- `keyId`: the stable opaque identifier of that account's statement-purpose key;
- `publicKey`: the canonical unpadded Base64URL encoding of its raw 32-byte
  Ed25519 public key.

An authored Party may omit concrete binding values. The inherited field/type
declaration is not a supplied concrete key. If the author actually supplies a
binding, both values must be complete and exactly equal the authoritative key
for the mapped account. A partial, foreign-account or mismatched binding is
rejected; it cannot select another account, key or public-key material.

The authoritative concrete binding is included in the document **before** its
initial identity is computed. The accepted plan retains the bound document,
initial identity, exact runtime selection and public account/key associations.
The same account mapped to multiple Party roles uses the same key and binding.
The bootstrap handler does not create a different key per role or document.

## Concurrency, retry and recovery

Concurrent first use must converge on one durable account/purpose key. An
accepted retry uses the retained key, binding, document and initial identity.
Process restart or recovery must load the same custody record and retained
plan; it must not silently regenerate private material, substitute a key or
recompute an accepted document with a later binding.

An initialized account key may remain if a later bootstrap stage fails. Such
retained key initialization is not a signature or a business side effect. It
does not grant the caller access to the private key or permission to use it.
Existing idempotency and publication rules still govern the bootstrap outcome.

This version provides no key replacement or rotation operation for a bound
document. Reusing bootstrap or recovery must not replace an accepted binding.
Any future supported replacement requires an explicitly versioned contract and
the document's applicable authorization rules.

## Authority and retention

Public initialization is distinct from key use. It produces no business
signature, proof, QR, fulfilment permission or account delegation. An explicit
signing request must independently satisfy the host's current selected-account
signing authority. Documents without a proof requirement may contain this
binding without triggering signing or delivery.

Fresh-admission enablement and retained support are separate. Disabling new
admission must not remove support required to read, replay or recover an
accepted plan. Bootstrap plan format/readers and an optional document verifier
are separate compatibility obligations. No runtime implementation, migration or
deployment is installed by this package archive.
