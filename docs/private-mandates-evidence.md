# Private mandates as an additive package

This is an unpublished candidate. It lets the participants of a document decide an
agent's operation without reading the mandate: the represented party's own document
processor writes a signed statement on the party's evidence timeline. The rules are
`blue-private-mandates/spec/private-mandates.md`; this page is informative.

## The package

`blue-private-mandates` `0.1.0-preview.12` (namespace `PrivateMandates`) requires the
unchanged `blue-coordination` `0.2.0-access-events.1` and `blue-mandates`
`0.3.0-preview.1`. No other source, archive, identity, lock or catalogue row
changes. It exports six types:

- `Timeline Channel with Evidence`: a `Coordination/Timeline Channel` with
  `evidenceTimeline` and `statementSignerKey`;
- `Statement Entry` (`statement`, `signature`) and `Rejection Entry` (`document`,
  `operationEntry`): the two messages on an evidence timeline;
- `Mandate Statement`: the statement a Statement Entry carries, a Blue node with
  five values whose BlueId the signer signs;
- `Mandate Commitment Authority`: a `Mandates/Authority` with the salted mandate
  commitment and no `mandate` reference;
- `Mandate State Attestation`: the signer's own record of the mandate state it
  evaluated, which a statement commits to.

Preview.12 removes the mandate processor and its key from the protocol, and
`mandateCommitment` from the statement. How the signer establishes the mandate's
state is its own responsibility: it processes the mandate itself or reads the
state from another processor, and either way it answers for the result. The
statement still says which state the signer took into account: `statementCommitment`
is the salted commitment to the signer's attestation of that state, and the
statement is signed. M is bound through `entry`, the final id of the operation
entry, whose claim carries M.

| Item | Version | BlueId |
| --- | --- | --- |
| Private Mandates package | 0.1.0-preview.12 | `8jY83mF3kPbyhVTMPNA35L9K6M3Q1xvEmcPu52ikLRTY` |
| Private Mandates protocol | | `AQJmPuy6om2w57BMnBj1GK6DE3F1WRpjdkFgF15WQZsV` |
| Private Mandates rules | | `H8AvYtAxdYyKJPiHFbeUz2fJWMRUY7hCvjsJoioovnbo` |
| `Timeline Channel with Evidence` | | `BcJQdMfmoVTW6yjvi93BQbF96huo2uq6ydkGEx1PRvxi` |
| `Statement Entry` | | `VKxKvdZCUtB4kvoka6AXgGCKB3D3BQs5q6aaDqbk14C` |
| `Mandate Statement` | | `E5n83uXoGPcoqxTEg8iU2cUiPuFoHCva4EVzEPjmxzn9` |
| `Rejection Entry` | | `Dz1PPbAub35f1vJTiL2mAHmVVzW5gsh358Uy3fhXWvNa` |
| `Mandate Commitment Authority` | | `EpEnGSNuvAdTTc5mgixLVfSDgwm2YtBXAhkz75W5XWSc` |
| `Mandate State Attestation` | | `8y51Mue4sD2MJzhZS9dPQLpNyVVSwRHHFufTao1K4FJH` |
| Coordination package (required, unchanged) | 0.2.0-access-events.1 | `4gmSjwn3DCYBVeDieXxuXgsPvvz2dU6ovFXnnuyv2RjA` |
| Coordination protocol (unchanged) | | `4YRV74QByZidyvspvbhZvx9Mfod16dHNCqCVbkKditGc` |
| Coordination rules (unchanged) | | `26NVkgkaq67dYNCRvZASHJvKQUQe1JM1Q3WcLK1NT5dG` |
| Mandates package (required, unchanged) | 0.3.0-preview.1 | `4kaMxybWTTeTpkzUtoYVUPk8dUo3HxKM5MG5joxN6LFL` |
| Mandates protocol (unchanged) | | `5c8ajquAmaKYGFf4LaZpc89DaNBa2QSDb8A4H7z1zwDk` |

`PACKAGES.json` is the authority for every current package identity and checksum.

The package adds types under its own rules and defines no transport type. A
Coordination type names the exact Coordination rules, so adding the evidence rules
there would give every Coordination type, and every package that embeds one, a new
identity. A document with an evidence channel therefore uses the transport types of
the unchanged Coordination publication, and a timeline provider needs no support
for this package:

| Transport type | BlueId, the same with and without evidence channels |
| --- | --- |
| `Coordination/Signed Timeline` | `EzfsjTUabtmb2KAMy7LHDrM9ffQzbx7JvXsGVSr6wh73` |
| `Coordination/Timeline Entry` | `G4dok8HLuBFPutTwD4h71y3y6ph7esA6qJGtDvoYAxKV` |
| `Coordination/Timeline Provider` | `AT9pX83cgt2mw9EPutC3dHKeWU8Ruj4TXB2cbTkBRxS7` |
| `Coordination/Provider Descriptor` | `kqnzQTYbwKbwvRTR4GT8P1WTfCY7EW6GKizMGT6VwNs` |
| `Coordination/Timeline Completeness Guarantee` | `2j2ZNTZnv3w6GC3XxoUG7pe35gVHJLaKqiHQjdHXAcHH` |
| `Coordination/Timeline Channel` | `GCd3gAEibsaZi1vdhFhTSfRch1HPruFcE1pgm9eAMKwy` |

A host learns that a document needs the protocol from the exact type identity of
`Timeline Channel with Evidence`, which names these rules; there is no separate
capability declaration.

## What is trusted

A statement is a signed assertion and nothing more. No processor other than the
signer checks the evaluation. The signer answers both for the mandate state it took
into account and for the evaluation of that state, whether it processed the mandate
itself or read the state from another processor. `statementCommitment` ties the
signed statement to the signer's attestation of that state (its exact attestation
input, §6 of the rules), so when the mandate is later disclosed for review, with the
salt and the attestation, a reviewer recomputes the commitment and can tell a wrong
state from a wrong evaluation of the stated state; both are the signer's. The other
participants accept the signer's key by accepting the document: the represented
party's channel names it, and it changes only through the document's own program.
For every operation the evidence timeline decides, each processor records the
deciding entry of T and, for a statement, its `statementCommitment`, outside the
document state (§7 of the rules), so a review of the processing history can tell
it from an operation decided under a mandate named in clear.

What stays trusted to the signer: that S results from exactly the entries of
`position`, owner approval and unchanged program and participant bindings of S, the
completeness of `documents`, dependencies that are not a channel contract (documents
referred to without embedding, evidence timelines, anything a contract reads when it
runs), the two timer bounds and `authorityPackage`, and the evaluation of S. A signer
that relies on another processor for the state relies on it under its own
responsibility; the protocol names no such processor. Attestations are not signed,
so an attestation by itself proves nothing about who made it: it is the signer's
only through a signed statement whose `statementCommitment` opens to it, which a
reviewer checks with the salt. Two signed statements whose commitments open to two
attestations with one `previous` or one `sequence` are evidence of equivocation by
the signer of that key; checking it discloses the salt, and with it the link from M
to the mandate for every operation under that salt. Nothing shows that every
attestation was handed over.

The signer may sign after the mandate has moved on: a timer fired, a timer was
cancelled or replaced, or the owner wrote to the mandate after K. The attestation
still describes S, the state strictly before K, including the timer firing applied
in S and the firings pending in S (§9 of the rules, Attesting an earlier state). A
host that runs a signer therefore keeps, for each timer registration, where in the
mandate's history it was created and where it ended; a signer that cannot tell
gives no verdict and the operation waits.

## Confidentiality and known limits

- **A shared timeline discloses the mandate.** A reader is granted whole timelines
  (Coordination §2.1, §7.1). If a timeline that a channel of the mandate binds is
  also bound by a channel of the target document, its readers see the mandate's
  operations in clear. Keep the mandate's timelines, the agent's and the holder's,
  separate from those of the target document; Mandates allows it (§2).
- **The agent can disclose what it knows.** Confidentiality towards the other
  participants holds only as far as the agent keeps it. Handing the agent ready
  values of M limits what it can disclose.
- **Linkage.** With one salt per mandate every operation under it carries the same
  M, and statements made from one attestation carry the same `statementCommitment`.
- **The represented party can stop the document.** With no deciding entry the
  document waits, also for the other participants, and an admitted agent can cause
  this with any M. While it waits, the party can read later entries of the others
  before it decides. There is no deadline.
- **A faulty mandate leaves the operation waiting.** The signer's verdict is the
  one Mandates gives for the mandate named in clear. Where a processor of a mandate
  named in clear stops the document with an error (a mandate fault, a predicate
  error or exhausted gas before a grant passes), the signer has no verdict and signs
  nothing, so the operation waits until the represented party writes a Rejection
  Entry. The verdict is the same; the consequence for the document differs.
- **Two statements.** A signer can sign `true` and `false` for one operation. The
  first deciding entry counts; the two signatures together are evidence against it.
- **What an observer learns.** `AUTHORITY_EVIDENCE_DENIED` tells that a signer
  stated a denial; `AUTHORITY_EVIDENCE_REJECTED` tells nothing about why. The time
  between the operation and the deciding entry is visible to the readers of T.
- **An entry on T that cannot be admitted** (an unresolvable or invalid reference,
  or a Statement Entry whose content does not conform to its typed schema, such as
  a verdict that is not a Boolean) blocks T until timeline import can skip an entry
  it cannot read. A timeline provider accepts such an entry: it computes only the
  entry's identity. Every reader then refuses the range that holds it, and an
  operation decided from T waits, with nothing recorded.
- **Ed25519 on the host.** A host that implements the protocol needs a working
  Ed25519 routine. A host without one does not support the protocol: it refuses a
  document with an evidence channel as §2 of the rules states, or does not start
  at all; it does not run such a document and leave its operations waiting. Core's
  Java host checks for the JDK's Ed25519 (provider `SunEC`) when it starts and,
  where the protocol is switched on, does not start without it. The processor
  checks every property of the key and the signature that §10 names, other than
  the equation itself, before it calls the routine. A routine that then fails to
  answer is a failure of the host, not of the entry: the classification is
  *unfinished* (§8.4), the step decides nothing and is repeated when the host works
  again. A library's refusal
  of particular content before that point means the condition does not hold.

## What the schemas enforce

The Language schemas enforce the required fields, the key and commitment lengths,
at most two valued fields of the claim, and the attestation's required fields, id
lengths, at least one position row and the three parts of a timer bound. The
schemas of `Statement Entry` and `Mandate Statement` type their fields (four Text
values and a Boolean verdict, `statement` a `Mandate Statement`, `signature` a
Text); the Language decides conformance, also for subtypes of Text and Boolean.
Everything else is a native rule: the exact type of the statement node, its exact
field set with no other part, the forms of ids, hex values and the signature, and
the three comparisons. The conformance tool below records the exact Language outcome
of each boundary case: schema rejections, values the schema admits and the processor
rejects or skips, references that leave admission incomplete, and member-id forms.

## A statement test vector

The worked example of §8.5 of the rules uses made-up statement ids: a real one
depends on the BlueId of `Mandate Statement`, which names the rules text. This is
the same statement with the real channel type of this publication, its real
statement id and the signature with the secret key of RFC 8032 §7.1 test 1. The
conformance tool below computes it (`statementTestVector` in its output).

```yaml
type: {blueId: E5n83uXoGPcoqxTEg8iU2cUiPuFoHCva4EVzEPjmxzn9}   # PrivateMandates/Mandate Statement
channelType: BcJQdMfmoVTW6yjvi93BQbF96huo2uq6ydkGEx1PRvxi
targetState: HK1RiEymW5yYZy6Y6cquarWa3ncst4EhanHeVvVB1cso
entry: HJTyj4yKfEkbZRULXBUmD1mbzibnTeERNVuYfyRXenur
statementCommitment: c72990a40f78bc73e769a7bd0bd0cddb35371d9ec227f4ca1c5843f4b115066c
verdict: true
```

    statement id                       = DUYzmpS17R8B8xR6orDAkjbXwMDLhhfzmHB4TfbE8svw
    SHA-256( statement signing input ) = c5e7f724e50cef8db59931369e32650bb6e99f762534afabc6d0cbf1ee96afd7
    statementSignerKey                 = d75a980182b10ab7d54bfed3c964073a0ee172f3daa62325af021a68f707511a
    signature                          = 95d5c72e4392fc513734cfada4fe8ce79d3287ac5a82eb42c3019cb817a2bf85ae07b8ca782541805ee81a031d0072f2501a73b799106deb52537ea410615e0d

## Build and verify

With Java 21 and `BLUE_JAVA_CLASSPATH` set to the qualified Language runtime jars:

```sh
python3 tools/build_final_gas.py all
python3 tools/sync_catalogues.py --check
python3 tools/release.py check
python3 -m unittest discover -s tools -p 'test_release.py'
python3 tools/check_admission_scope.py   # Python 3.13
```

A change of the rules text needs these steps before the build: update
`spec/frozen.json`, build once to read the new rules BlueId, and put it in the
`specification` of every type of the package. No other package is rebuilt.

The native schema check:

```sh
mkdir -p reports/private-mandates/classes
"$JAVA_HOME/bin/javac" -cp "$BLUE_JAVA_CLASSPATH" \
  -d reports/private-mandates/classes tools/PrivateMandatesTypesConformance.java
"$JAVA_HOME/bin/java" -cp "reports/private-mandates/classes:$BLUE_JAVA_CLASSPATH" \
  PrivateMandatesTypesConformance .
```

These checks cover Language schemas, archive integrity and reproducibility. Native
execution, the host capability, the signer and the verification of a statement are
qualified in Core. Semantic cards for the new type identities are produced by the
workflow described in [semantic cards](semantic-cards.md).
