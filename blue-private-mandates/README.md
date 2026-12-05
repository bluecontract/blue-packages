# Blue Private Mandates

`blue-private-mandates` **0.1.0-preview.12** lets the participants of a document
decide an agent's operation without reading the mandate. The agent's operation
carries a salted commitment to the mandate, and the document processor of the
represented party writes a signed statement on the party's evidence timeline that
says whether the mandate authorizes the operation. The package requires the unchanged
`blue-coordination` 0.2.0-access-events.1 and `blue-mandates` 0.3.0-preview.1. No
transport type and no Mandates type has a new identity.

- [Specification](spec/private-mandates.md): the channel, the entries on the
  evidence timeline, the authority claim and its commitment, the attestation, the
  statement and its signature, how a processor decides an operation, and what the
  signer checks before it signs.
- `Timeline Channel with Evidence`: a `Coordination/Timeline Channel` that also
  names `evidenceTimeline` and `statementSignerKey`.
- `Statement Entry` (`statement`, `signature`) and `Rejection Entry` (`document`,
  `operationEntry`): the two messages on an evidence timeline. The Statement Entry
  schema types its fields; the Rejection Entry schema is open. The processor
  checks an admitted entry and skips one that is not well formed; an entry whose
  content does not conform to its schema cannot be admitted and blocks the
  evidence timeline.
- `Mandate Statement`: the statement, a Blue node with five typed values (channel
  type, target state, operation entry and statement commitment as Text, verdict as
  Boolean). The signer signs its BlueId. The operation entry binds the mandate
  commitment its claim carries; the statement commitment is the signer's salted
  commitment to its record of the mandate state it evaluated.
- `Mandate Commitment Authority`: a `Mandates/Authority` that carries the salted
  mandate commitment and the holder actor, with no `mandate` reference.
- `Mandate State Attestation`: the signer's own record of the mandate state it
  evaluated. It is not signed; the signed statement commits to it, and the
  signer's attestations of one mandate form a hash chain through `sequence` and
  `previous`.

A statement is a signed assertion, not a demonstration: the signer answers for the
mandate state it took into account and for the evaluation, whether it processes
the mandate itself or reads its state from another processor. Verifying a
statement is computing the BlueId of its node, one signature check and three
comparisons of texts. A
rejection decided from the evidence timeline has one of two reasons,
`AUTHORITY_EVIDENCE_DENIED` (a statement with `verdict` `false`) or
`AUTHORITY_EVIDENCE_REJECTED` (a Rejection Entry). While no entry decides an
operation, the document waits; there is no deadline.

`Mandates/Mandate Authority` with a clear mandate reference stays supported and
unchanged. A runtime must explicitly support this package's protocol; a host
without it refuses a document that declares the channel: it processes nothing of
it and finalises nothing. Installing this data package grants no native support.

Type names, field names and encodings are fixed; open points are listed in §11
of the specification. This is an unpublished candidate. Build and verify from the
repository root:

```sh
python3 tools/build_final_gas.py blue-private-mandates
python3 tools/build_final_gas.py blue-private-mandates --check
```
