# Private Mandates: operations decided by a signed statement

Protocol name: `Private Mandates / statement-decided operation authority/1`
Package namespace: `PrivateMandates`
Release status: Core Java integration preview (0.1.0-preview.14), 7 December 2026

This package lets the participants of a document decide an agent's operation
without reading the mandate. The agent's operation carries a salted commitment to
the mandate. The represented party's document processor evaluates the mandate and
writes a signed statement of the result on the party's evidence timeline. Every
other processor decides the operation from that statement.

The package requires the exact Coordination publication and the exact Mandates
publication it was built against. It is additive: it changes no type of either,
defines no transport type, and `Mandates/Mandate Authority`, which names its
mandate in clear, keeps its rules. The type names, field names and encodings of
this text are fixed; changing one gives new exact identities. Open points are
listed in §11.

**Conformance.** The key words MUST, MUST NOT, SHOULD and MAY are to be
interpreted as in BCP 14 (RFC 2119, RFC 8174) when, and only when, they appear in
capitals. A sentence in the present tense that states what a processor or signer
does is a requirement as well. Paragraphs headed *Note* are informative.
Explanations, trust model and deployment advice are in
`docs/private-mandates-evidence.md` and are not part of this text.

## 1. Conventions and terms

**Bytes and texts.** A *hex* value is written with the characters `0-9a-f` only,
two characters per byte, the first byte first. `||` joins byte strings with nothing
between them. LF is the byte 0x0A. Every text named here is ASCII and texts are
compared byte for byte.

**Ids.** A *plain id* is the text of a BlueId without `#`: 32 to 44 characters that
decode canonically to exactly 32 bytes (LANG-ID-ENCODING, Language §4.4). A
*member id* names a member of a finalized cyclic set (Language §12.3): a plain id,
`#`, and the member's index in decimal with the digits `0-9`, either `0` or
beginning with `1-9`. This text allows an index of at most 9 digits, so a member id
is 34 to 54 characters. A *final id* is a plain id or a member id.

The final id of a node is the id under which the Language established it as final
content: its member id when it is a member of a finalized cyclic set, and its
plain id otherwise. The BlueId of a member's detached body is never its final id
(Language §12.4). A reference `{blueId: …}` and the same content written in full
have the same final id (LANG-REFERENCE). Two final ids are equal only as texts, so
`X#0` and `X` differ. Where a position allows only a plain id, this text says so,
and a member id there is not well formed.

**Initial state.** The *initial state* of a document, the target document or a
mandate, is its final id before initialization: the id under which Contracts
captures the document before any initialization changes its content (Contracts
C19). It names the document for its whole life.

**Fields.** The fields of a node are its fields in the Language sense. `name` and
`description` are labels (LANG-LABELS), not fields: a rule that a node has exactly
certain fields does not count them.

**Order.** The *order key* of an input is the one Coordination and Time define
(Coordination §2.4, Time §6): (timestamp, source id, entry id), compared by the
timestamp as an integer, then by the source id and then by the entry id as ASCII
byte strings. For a timer firing the source id is the plain id of its Timer
Source and the entry id that of its Timer Entry.

**Symbols.** These symbols have one meaning throughout:

| Symbol | Meaning |
|---|---|
| E | The agent's operation entry, a `Coordination/Timeline Entry` |
| K | The order key of E |
| D | The state of the target document strictly before K |
| M | The mandate commitment E carries (§4) |
| T | The evidence timeline of the target channel (§3) |
| S | The mandate state the signer evaluated, strictly before K (§6) |

The *target channel* of E is the channel that the Operation Request of E names, as
in Mandates §6; it belongs to the represented party. "In force before K" means as
held in D.

**Roles.**

- The *agent* writes E on its own timeline with a `Mandate Commitment Authority`.
- The *represented party* is the holder the claim names and owns the target
  channel.
- The *signer* is the document processor of the represented party that holds the
  mandate, establishes the mandate's state, and signs statements (§9). Whether it
  processes the mandate itself or reads its state from another processor is its
  own decision; either way it answers for the state it took into account (§6).
- A *processor* is any processor of the target document. It decides E by §7.

**Trust and waiting.** A counterparty can rely on the agent's operation only once
a processor has decided E from an entry on T (§7 step 4), not when E is written at
K. Whether and when the represented party writes a Rejection Entry is its policy,
carried out by its signer or by another process of its own; this text requires no
such entry (§9). A party whose policy is to wait for a statement keeps the
document waiting until an entry decides E, and no rule of this text ends that wait
(§7, §11).

## 2. Exported types

| Type | Kind | Content |
|---|---|---|
| Timeline Channel with Evidence | `Coordination/Timeline Channel` | Participant channel that also names T and the statement signer's key (§3) |
| Statement Entry | message of a Timeline Entry on T | One statement and its signature (§5, §8) |
| Mandate Statement | the `statement` of a Statement Entry | What the signer states about one operation (§8) |
| Rejection Entry | message of a Timeline Entry on T | "E is not to be processed in this document" (§5) |
| Mandate Commitment Authority | `Mandates/Authority` | Authority claim that carries M and names no mandate (§4) |

The Language schema of these types enforces part of the rules below: required
fields, lengths and value types. Content it refuses is not Blue content, and a
`Timeline Entry` that holds such content is inadmissible as Coordination states
for any entry. Every other rule of this text is checked by the processor or the
signer itself, from the content named, and MUST NOT be left to the schema.

**Host support.** A processor MUST explicitly support this exact protocol before
it decides anything under it; installing this data package grants no native
support. A host that does not support it MUST refuse a document from the point
where its state first holds an evidence channel (§3): from there it processes
nothing of the document and finalizes nothing, that is, it records no outcome of an
input and commits no new state of the document. For the initial document it
processes no input; for a contract added later it stops before the input that
adds it. A host that later supports the protocol continues from the same point.
A host MUST NOT treat the channel as a plain `Timeline Channel`. A host that
supports the protocol processes a document without such a contract exactly as
Coordination states, with one exception: a commitment-decided operation (§4) of
such a document is decided by §7, which rejects it in step 2 because its target
channel is not an evidence channel.

## 3. The channel

`Timeline Channel with Evidence` inherits `timeline` and `actor` from
`Coordination/Timeline Channel` and adds two required fields:

| Field | Content |
|---|---|
| `evidenceTimeline` | T, a `Coordination/Signed Timeline` |
| `statementSignerKey` | The Ed25519 public key under which statements for this channel are verified, a `Coordination/Ed25519 Public Key` |

1. A contract is an *evidence channel* exactly when its type is, by ancestry,
   `Timeline Channel with Evidence` of this package. A contract of any other type
   is not, also when it had this type in an earlier state.
2. The channel is an ordinary input source for its `timeline`, as a
   `Timeline Channel` is. In its role as evidence timeline T delivers no input and
   takes no part in completeness, candidate selection or ordering of the
   document; nothing is required of T before the document starts. T is read only
   in step 4 of §7. When T is also the `timeline` of a channel, its entries are
   inputs through that channel as for any channel's timeline.
3. The two fields are read from D. A field changes only through the document's
   own program; Contracts and the Language decide whether such a change is valid.
   A changed field applies to operations evaluated on a state that holds it.
4. The fields are *well formed* only if all hold:
   - `evidenceTimeline` is, by ancestry, `Signed Timeline` of the required
     Coordination publication, and the BlueId of its `provider` equals the BlueId
     of the `provider` of the channel's `timeline`, compared as texts;
   - `statementSignerKey` is a well-formed key (§10.1).

   A document may hold an evidence channel whose fields are not well formed. No
   input is rejected for producing one; an operation decided on it is rejected by
   §7 step 2.
5. Two channels of the same document MAY name the same T. An entry on T counts
   for a channel only when T's provider attributes it to that channel's `actor`.
6. An evidence timeline SHOULD be named by channels of one document only.
7. Entries on T SHOULD be written only by the `actor` of a channel that names T.
   An entry attributed to another actor counts for no channel (rule 5) and only
   lengthens T.
8. Reader access to T is given by T's own Timeline Access document, handled as
   for the document's other timelines.

A participant without representatives may use a plain `Timeline Channel`.

## 4. The authority claim

The agent writes E with a `Mandate Commitment Authority` where Mandates places a
`Mandates/Mandate Authority`:

```yaml
type: Coordination/Timeline Entry
actor: {blueId: ACTUAL_AGENT}
timeline: {blueId: ADMITTED_AGENT_TIMELINE}
timestamp: 200
onBehalfOf:
  type: PrivateMandates/Mandate Commitment Authority
  actor: {blueId: HOLDER}
  mandateCommitment: <M>
message:
  type: Contracts/Operation Request
  ...
```

| Field | Content |
|---|---|
| `actor` | Inherited from `Mandates/Authority`: the represented party |
| `mandateCommitment` | M: 64 hex characters |

The claim is *well formed* only if its fields, beside its type, are exactly
`actor` and `mandateCommitment` and `mandateCommitment` is 64 hex characters.

**The commitment.**

    M = hex( SHA-256( salt || id ) )

`salt` is 32 bytes. `id` is the initial state of the mandate (§1), written as its
ASCII text. Nothing separates, prefixes or ends the two. A
statement does not carry M: it names E, whose claim carries M (§8.1).

**The salt.** The salt is 32 bytes, chosen and held by the signer. The signer MAY
use one salt per mandate or a fresh salt per operation. With one salt per mandate
every operation under the mandate carries the same M, so the readers of the
document can link those operations to one another, though not to the mandate; a
fresh salt per operation makes them unlinkable, and the signer then keeps one salt
per operation. No processor other than the signer sees a salt, so no processor
checks it.

**Which claims this text decides.** An operation whose entry has the actor and
the timeline of the target channel is a *direct operation* of that channel's
participant, whatever claim it carries: as Mandates §6 step 2, direct
participation decides it under the rules of Coordination, its claim is not
evaluated and T is not read for it. Any other operation is *commitment-decided*
when the exact type of its authority claim is `Mandate Commitment Authority` of
this package; ancestry does not count. Section 7 decides every
commitment-decided operation of the document. An operation of the document (§7)
that is not direct and whose claim's exact type extends `Mandate Commitment
Authority` has an authority wrapper that no supported protocol decides and fails
closed, as Mandates §1 requires: it is rejected from D with the reason
`AUTHORITY_DENIED`, without reading any evidence timeline. A claim of `Mandates/Mandate Authority` keeps the rules of Mandates,
also on an evidence channel.

## 5. Entries on the evidence timeline

Both entry kinds are the `message` of an ordinary `Timeline Entry` on T. The
schemas of `Statement Entry` and `Mandate Statement` type their fields: `statement`
is a `Mandate Statement`, `signature` a Text, and the values of §8.1 are Text and
Boolean. Whether content conforms to them is decided by the type rules of the
Language when the entry is admitted, also for a value whose type extends Text or
Boolean. Content that does not conform is not Blue content: the entry that holds
it cannot be admitted and blocks the reading of T at that entry (References in
entries below, §7 step 4, §11). The schema of `Rejection Entry` names its fields
and constrains nothing: they name any document and any entry, so no narrower type
fits them. Whether an admitted message of one of the two types is well formed is
decided by the processor from the entry alone; an entry that is not well formed is
skipped (§7).

**Statement Entry.**

| Field | Content |
|---|---|
| `statement` | The statement: a `Mandate Statement` (§8.1) |
| `signature` | The signer's signature over the statement (§8.3): a Text of 128 hex characters |

An admitted Statement Entry is well formed only if all hold:

- its fields are exactly `statement` and `signature`;
- the node in `statement` names its own `type`, and that type is exactly
  `Mandate Statement` of this package. The type is not taken from the schema of
  `Statement Entry`: a node without `type` is not well formed, although the field
  is typed `Mandate Statement`. Ancestry does not count, so a node of a type that
  extends it is not well formed;
- the node has no part beside its type and exactly the five fields of §8.1: no
  `name`, `description`, `contracts`, `schema` or other part;
- each value of §8.1 has the form §8.1 gives;
- `signature` is 128 hex characters.

That each value is a Text or a Boolean is decided by admission (above), not by
this list. A value's own type, when it extends Text or Boolean, and labels on a
value do not affect well-formedness: the form of §8.1 is checked on the text or the
Boolean the value holds. This is decided on Blue content. A `statement` written as a reference
`{blueId: …}` is the node it names, with the same BlueId and the same meaning as
the node written in full. A value written as a reference is the content it names:
a reference to a Text is that Text, while a reference to a document is that
document, which does not conform to Text, so the entry cannot be admitted.

**Rejection Entry.**

| Field | Content |
|---|---|
| `document` | The target document, named by its initial state (§1); usually written as `{blueId: …}` |
| `operationEntry` | E, named by its final id; usually written as `{blueId: …}` |

A Rejection Entry is well formed only if its fields are exactly `document` and
`operationEntry`. It *names this document and E* when the final id of the node in
`document` equals the target document's initial state (§1) and the final id of the
node in `operationEntry` equals the final id of E. It needs no
signature: it counts because T's provider attributes it to the channel's actor.

**References in entries.** A `{blueId: …}` value anywhere in an entry, in any
field and at any depth, is a reference that the Language opens when the entry is
admitted. A reference whose content the reader cannot obtain leaves admission of
the entry incomplete until the content is available; a reference with content
beside `blueId`, or whose `blueId` is not a final id, makes the entry not Blue
content. Either blocks the reading of T at that entry (§7 step 4). A message of
any other type is admissible or not by its own type.

## 6. The evaluated mandate state

S is the state of the mandate that the signer evaluates for E: the mandate's state
strictly before K (§9). It is a document state, named by the final id (§1) of its
root document, the *state id*. A document that S embeds is part of that root's
content: the root holds it at its embedding path, as a reference to the embedded
document's final id or, in a cyclic set, as a member of the same finalized set, so
the state id covers every embedded document of the snapshot. Nothing about S is
written on the evidence timeline or anywhere else in the protocol, and no processor
reads S. A statement commits to S through these bytes:

    mandate state input = UTF8( "blue.private-mandates.mandate-state" ) || LF || UTF8( state id )

where the state id is the final id of S, a plain id or a member id, as its ASCII
text, and no byte follows it. The statement that commits to S is signed (§8.3); S
itself is not.

**Timelines of S.** S *depends on* a timeline through a channel when, for S's root
or a document it embeds, a contract whose type is, by ancestry, a Coordination
`Timeline Channel` or `Public Timeline Channel` names it (for a `Public Timeline
Channel`, the timeline its `provider` and `url` denote). These are the timelines
of the required source set of Coordination §12 step 1. An `evidenceTimeline` is
not one, since it is not an input source (§3).

## 7. How a processor decides a commitment-decided operation

E is an *operation of the document* when its Operation Request is addressed to
the document as Contracts C08 selects recipients: an explicitly addressed request
names in `document` a state of this document, and a request without `document`
names in `channel` a channel of D. Any other E is not an operation of the
document; this text does not decide it, and Coordination and Contracts give its
outcome.

A processor decides every commitment-decided E that is an operation of the
document by these steps, in this order. The first step that ends the procedure
decides E.

1. **Newness.** The newness rules of the channel lifetime through which E is
   delivered apply first (Mandates §6 step 1 names them): the lifetime's
   checkpoint (Contracts C12), no second invocation of an operation already
   consumed through another channel (Contracts C10), and Coordination's
   explicit dispositions of inputs already decided (Coordination §12). An E that
   is not new is skipped: it is not processed again, nothing below is checked
   for it, it is not rejected and T is not read for it. End.

2. **Rejection from the claim and the channel.** E is rejected from D with the
   reason `AUTHORITY_DENIED`, without reading T, when any of these holds:
   - the claim is not well formed (§4);
   - the target channel does not exist in D or is not an evidence channel (§3);
   - the fields of the target channel are not well formed (§3);
   - the claim's `actor` is not the `actor` of the target channel;
   - D holds no contract whose type is, by ancestry, `Coordination/Timeline
     Channel`, an evidence channel included, with the actor and timeline of E (the
     delegate participant);
   - D's actor policy does not allow E as a delegated action.

   Every rejection of this step, and the rejection of a claim whose exact type
   extends `Mandate Commitment Authority` (§4), has the reason
   `AUTHORITY_DENIED`, also where the target channel does not exist in D and
   where Contracts would give the same input another reason. End.

3. **Delivery validation.** E is rejected from D, without reading T, when the
   delivery validation of Contracts on the target document fails (C08, C09): the
   named operation is declared on the target channel, a required exact document
   version is D, and a declared request definition matches the request. The
   reason is the one Contracts gives that failure: `INVALID_TARGET_OPERATION`,
   `STALE_DOCUMENT_PRECONDITION` or `INVALID_REQUEST`. That the target channel
   exists and that a channel of D takes E as input is decided by step 2 and is
   not checked again. End.

   Nothing else is checked before T is read. In particular the execution of E's
   operation and its handlers come only after T has decided E.

4. **The evidence timeline.** The processor reads T from its first entry in its
   authenticated chain order, not in order of arrival, and takes each entry X in
   turn, also an entry that precedes E:
   1. X is not attributed by T's provider to the target channel's `actor`: take
      the next entry.
   2. X is a well-formed Rejection Entry that names this document and E: E is
      rejected with the reason `AUTHORITY_EVIDENCE_REJECTED`. End.
   3. X is a well-formed Statement Entry: classify it by §8.
      - *Unfinished*: the processor records no outcome for E and commits no
        state, repeats the classification of X later, and does not take a later
        entry before it. End for now.
      - *Matching* with `verdict` `true`: E is authorized and executed under
        the target document's own rules. End.
      - *Matching* with `verdict` `false`: E is rejected with the reason
        `AUTHORITY_EVIDENCE_DENIED`. End.
      - *Skipped*: take the next entry.
   4. Otherwise (an entry of another type, or an entry of one of the two types
      that is not well formed, or a Rejection Entry that names another document
      or operation): take the next entry.

   When the processor has taken every entry of T it holds, E waits: the processor
   reads T again when T has grown. E also waits while the processor has no access
   to T, while T is not found at its provider, and while an entry of T cannot be
   admitted (§5). Absence, a read failure or a missing entry is never a decision.
   When the processor holds two contradictory chains of T, that is an integrity
   failure of the source (Coordination §9, §12): the processor retains the
   evidence and the document stops with Coordination's source integrity failure
   for T. E is not decided, and decisions already recorded stand. This applies to
   T only; every other source keeps the rules of Coordination.

Later entries for an E that step 4 has decided do not change the decision,
whatever they carry. Whether a processor records them is open (§11).

**Waiting.** The document processes its inputs in order-key order. While E waits,
no input after K is processed, also not an input of another participant. No rule
of this text ends the wait (§11). Until an entry on T decides E, a counterparty
cannot rely on E (§1, Trust and waiting).

**What is recorded.** A processor records a rejection with its reason. For every
E that step 4 decides, authorized or rejected, a processor MUST record the entry
of T that decided it, by its final id, and for a decision by a Statement Entry
that statement's `statementCommitment`, so that a participant who reviews the
processing history can tell an E decided from T from one that Coordination decided
under a mandate named in clear. Every processor records the same reason for the
same E, because the steps decide from D and from T's authenticated chain only. This
holds as long as T's provider does not sign two competing histories of T
(Coordination §9); when a processor holds two, the document stops as step 4
states. The represented party's policy on whether and when to write a Rejection
Entry, its signer's or that of another process of its own, changes what T holds
and when; it never changes how a processor decides from what T holds, so
processors agree whatever that policy is. A
processor records these outside the document state and MUST NOT write a reason,
the deciding entry or a `statementCommitment` into the document state, so none of
them changes the BlueId of any state.

## 8. The statement

### 8.1 Values

A *statement* is a node of the exact type `Mandate Statement` of this package with
exactly these five fields and no other part (§5). The schema of `Mandate
Statement` types the first four as Text and `verdict` as Boolean; the Form column
adds what the processor checks. An id is written as its text: a reference
`{blueId: …}` names the content it refers to, not the text of its id (§5).

| Field | Content | Form |
|---|---|---|
| `channelType` | The BlueId of `Timeline Channel with Evidence` of this package | Text: plain id |
| `targetState` | The final id of D | Text: final id |
| `entry` | The final id of E | Text: final id |
| `statementCommitment` | `hex( SHA-256( salt || mandate state input ) )`: the signer's salted commitment to the id of S, the mandate state it evaluated (§6, §9) | Text: 64 hex characters |
| `verdict` | Whether the mandate authorizes E (§9) | Boolean |

M is not a value of the statement: it is bound through `entry`. E carries exactly
one authority claim, and M is its `mandateCommitment`; the final id of E covers
that claim, so a statement whose `entry` is the final id of E is about M and about
no other commitment.

### 8.2 The statement id

The *statement id* is the final id (§1) of the node in `statement`, as text. It
is the same for the node written in full and for a reference to it (§5), and any
change of the node's content gives another one. The node has no part beside its
type and its five values, Texts and a Boolean (§5), so it is never a member of a
cyclic set and its statement id is a plain id. The statement id is written
nowhere in the entry; whoever needs it computes it from the node.

### 8.3 Signature

    statement signing input = UTF8( "blue.private-mandates.statement" ) || LF || UTF8( statement id )
    signature               = Ed25519( statement signing input )      64 bytes, R followed by s

where the statement id is its ASCII text and no byte follows it. The signature is
pure Ed25519 (RFC 8032) with the signer's key, accepted by the rule of §10.2. The
`signature` field of the Statement Entry holds its 64 bytes as 128 hex characters.

### 8.4 Classification of a Statement Entry

The processor classifies a well-formed Statement Entry (§5) with the key
`statementSignerKey` of the target channel in force before K, which is a
well-formed key (§7 step 2). The entry is *matching* only if both hold:

1. the three comparisons below hold, each as a text, byte for byte;
2. the 64 bytes of `signature` are a signature over the statement signing input
   of §8.3 that the rule of §10.2 accepts under `statementSignerKey`, where the
   statement id is the one the processor computes itself for the node of
   `statement` (§8.2).

| # | Value of the statement | Equals |
|---|---|---|
| 1 | `channelType` | The BlueId of `Timeline Channel with Evidence` of this package |
| 2 | `entry` | The final id of E |
| 3 | `targetState` | The final id of D, the processor's own state |

The values that the statement's values are compared with MUST come from the
processor's own D and from E as authenticated, never from the entry.
`statementCommitment` and `verdict` are compared with nothing. A matching entry
carries its `verdict`.

The order of the checks is free; only the result is normative. An implementation
that checks well-formedness and item 1 before item 2 never leaves unfinished an
entry that one of them skips.

An entry that is not matching is *skipped*: it is the same as no entry, is never a
denial, and its classification does not change: a processor may read T again
from its start on every attempt, and the result is the same. The classification
is a function of the entry's content, E, D and the channel; it uses no installed
file, configuration or other host state, and every processor reaches the same
result.

The classification is *unfinished* only when the processor cannot complete a
check whose result it needs for a cause outside the entry and the key: it was
stopped, ran out of memory, could not read its own data, or its signature routine
failed after the checks that this section requires before it. An implementation MUST NOT turn an error that a
library raises on particular content into an unfinished classification: an
exception or refusal of a base58, hex or point decoder, or of any check made
before the signature routine, means that the condition it checks does not hold.
Before it calls a signature routine for item 2, the implementation checks every
property of the key and the signature that §10 names, other than the equation of
§10.2 item 3. The routine's answer decides that equation; a failure of the
routine to answer is then a cause outside the entry and the key, and the
classification is unfinished. An implementation MUST NOT take a library's notion
of a valid key or a valid signature in place of §10 where the two differ.

### 8.5 Worked example

The ids are made up; `channelType` is not the BlueId of the channel type of this
package. The signer's key is the public key of test 1 of RFC 8032 §7.1 (secret key
`9d61b19d…7f60`).

    statementSignerKey   = d75a980182b10ab7d54bfed3c964073a0ee172f3daa62325af021a68f707511a
    channelType          = HhcFVPYPc2TvhvwwVmNAF6qUVBsU7Eex2APjDBUbNHHn
    targetState          = HK1RiEymW5yYZy6Y6cquarWa3ncst4EhanHeVvVB1cso
    entry                = HJTyj4yKfEkbZRULXBUmD1mbzibnTeERNVuYfyRXenur
    salt                 = 000102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f
    mandate (initial)    = rab1F73xd7pR5QjhCv1TFAtHpnq3hZPupgT6BTBZ54s
    M                    = 7dbabc5e4f68a135a0d7044a4bf56f4c6203a9636ac67fb9b5727240fc29279d
    mandate state (S)    = Fo3G5ADUwEeC5UgbC3UTH6WtxxrBQPknAaFQf6HuFUg7
    statementCommitment  = 603dea406f5ec13ed97e7461a53f102c323a08983757aa6be1910a3382a02f73
    verdict              = true

M is `hex( SHA-256( salt || mandate ) )`; the statement does not carry it, since
`entry` names E and E's claim carries it. `statementCommitment` is
`hex( SHA-256( salt || mandate state input ) )`, with the salt of M and the
mandate state input of §6 for the state id of S.

The message of the Statement Entry:

```yaml
type: PrivateMandates/Statement Entry
statement:
  type: PrivateMandates/Mandate Statement
  channelType: HhcFVPYPc2TvhvwwVmNAF6qUVBsU7Eex2APjDBUbNHHn
  targetState: HK1RiEymW5yYZy6Y6cquarWa3ncst4EhanHeVvVB1cso
  entry: HJTyj4yKfEkbZRULXBUmD1mbzibnTeERNVuYfyRXenur
  statementCommitment: 603dea406f5ec13ed97e7461a53f102c323a08983757aa6be1910a3382a02f73
  verdict: true
signature: f800e08dc0d1318ece8237015971f160c6d75fe7932e8e436a1166fbb8ae56d4eceae9dbd7f654af031a768d70aa7e489793ef987f62ff2cc9810b480b42f70e
```

The statement id is the BlueId of the node in `statement`. It depends on the
BlueId of `Mandate Statement`, which names this text, so the statement id below
is made up as well; the signature is the one for it.

    statement id                       = 6HRcHZmTWiq1hG7pp6tApeN72jcbTv1oK1Ygps83A49H
    statement signing input            = 76 bytes
    SHA-256( statement signing input ) = 2d7b24472dcebd128c5626acf5e2d3be2a7aea9f3f46448917533bf97c8712c7
    signature                          = f800e08dc0d1318ece8237015971f160c6d75fe7932e8e436a1166fbb8ae56d4eceae9dbd7f654af031a768d70aa7e489793ef987f62ff2cc9810b480b42f70e

A second example, with a target state that is a member of a cyclic set. All
values are as above except:

    targetState          = HK1RiEymW5yYZy6Y6cquarWa3ncst4EhanHeVvVB1cso#3
    verdict              = false
    statement id         = HDTrbhmi1rYCz2NELUqSwqTczZcQ8Jm3aMor4bcbqwJp   (made up)

    SHA-256( statement signing input ) = 587e736d1b08c9647e08fdadc6cc80c69426937c75dd0035c819d573e30262ca
    signature                          = 3556cd4f365f1973999d79f26dd870ff08b715395d1d9c45b6907df90cc02065d63e42e02fac1e5f0e037e5a4ebe1180bad04c02c7b8a3c63d6477fba806b404

## 9. The signer

The signer signs a statement for E only when all five conditions hold. No
processor repeats them; a statement asserts them.

1. *The mandate.* The signer holds a salt of 32 bytes and a mandate whose initial
   state (§1), written as its ASCII text, gives `M = hex( SHA-256( salt || id ) )`
   (§4). S is a state of that mandate.
2. *The state.* S is the mandate's state strictly before K: the state that the
   required Mandates publication gives the mandate from its initial state (§1)
   after exactly the inputs of its history whose order key is below K, whatever
   their source, timer firings included. The signer answers for S, with its owner approval and its unchanged
   program and participant bindings (Mandates §6 step 5), whether it processes
   the mandate itself or relies on another processor for it.
3. *Completeness.* For every timeline that S depends on (§6), the signer has
   established, from timelines it verified itself under Coordination, a complete
   prefix (Coordination §5: an explicit guarantee or authenticated successor
   evidence) with `completeBefore > K.timestamp`, and S includes exactly the
   entries of that prefix whose order key is below K. For E's own timeline, if S
   depends on it, E itself establishes this: S includes exactly the entries
   before E in that timeline's chain. Which providers it relies on is its own
   decision. An input source of the mandate's history below K that S does not
   depend on, such as the timeline of a channel removed before S or a managed
   dependency that S does not embed, is governed by condition 2: S results from
   exactly the inputs of that history below K.
4. *Timers.* Every timer firing applied in S has an order key below K, and the
   earliest firing pending in S, if there is one, has an order key above K. Both
   comparisons use the full order key (§1).
5. *The target.* D is the signer's own state of the target document strictly
   before K, and E is an input of that document that the signer has
   authenticated itself and for which its own processing of the document has
   reached §7 step 4.

**The verdict.** When the five hold, the signer's verdict for E is the result
Mandates §6 gives for S, D and E with the mandate named in clear: `true` where a
processor of the mandate named in clear authorizes E, `false` where it denies E,
and no verdict where it stops with an error or waits for content. Owner approval
and unchanged program and participant bindings (Mandates §6 step 5) are
properties of S that the signer established for condition 2; the verdict does not
check them again.

What follows restates that result for one S, D and E. Two of its rules are
normative here, also where Mandates leaves them implicit: the signer takes the
grants in the order of their keys compared as sequences of UTF-16 code units
(step 6), and a validation with no result, among them one that ends in an error,
gives no verdict, never `true` or `false` (step 6). The rest restates Mandates §4
and §6 and is informative. The *grants* are the entries of the scope of S. A grant
*applies* to E when its target names the target channel and the operation of E
and, if it pins an initial document, that document's final id is the target
document's initial state (§1). A grant has a document validation
(`target.documentValidation`), a request validation (`validation`), both or
neither. Each validation is evaluated
as Mandates §4 and §6 define, with S as `$document`, D as `targetDocument` and the
request payload of E as `request`, and with its own fresh gas ledger of
10,000,000 gas. It has one of three outcomes:

- *passes*: the evaluation completes with the Boolean true;
- *fails*: it completes with any other result, or a pattern of the validation
  does not match;
- *no result*: it ends in an execution error, meets an invalid operand, exhausts
  its gas ledger, or its predicate is statically inadmissible; the validation
  node is not an object or is not well formed under the Language (it violates
  its schema, its types are not compatible, a type it uses is on its own
  inheritance chain, LANG-TYPE-CYCLE, or its content is invalid in another way
  the Language defines); or the evaluation needs content the signer does not
  hold.

The verdict is given by the first of these steps that applies, in this order:

1. S is not, by ancestry, `Operation Mandate` of the required Mandates
   publication, or S is not a state that publication gives the mandate
   (condition 2): no verdict.
2. The status of S is not `Active`: `false`.
3. S lacks `authorityHolderChannel` or `authorizedActorChannel`: no verdict.
4. The actor of E is not the actor of the `authorizedActorChannel` of S, or the
   actor of the target channel is not the actor of its `authorityHolderChannel`:
   `false`.
5. S lacks its scope: no verdict.
6. Otherwise the signer takes the grants of the scope in the order of their keys
   compared as sequences of UTF-16 code units, and for each in turn:
   - a grant that has no target gives no verdict;
   - a grant that does not apply is passed over;
   - otherwise the signer evaluates the document validation, if any, and then,
     only when that passed, the request validation, if any; a grant with a
     request validation does not pass when E carries no request payload, and
     that validation is not evaluated. A grant *passes* when each of its
     validations passes. The first grant that passes gives `true`. An evaluation
     with no result gives no verdict. A grant with a validation that fails does
     not pass, and the next grant is taken.

   In each case that ends the step, later grants are not looked at.
7. No grant passes: `false`.

**No verdict, no statement.** When a condition fails or there is no verdict, the
signer signs nothing for E. This includes an M that matches no mandate the signer
holds. No rule requires the represented party to write a Rejection Entry then; E
waits (§7 step 4). Whether and when the party writes one is its policy (§1, Trust
and waiting). The represented party MAY write a Rejection Entry for E at any
time, also where the signer could sign a statement; a Rejection Entry and a
statement with `verdict` `false` both reject E and differ in the recorded reason.

**The statement commitment.**

    statementCommitment = hex( SHA-256( salt || mandate state input ) )

with the salt of M and the mandate state input (§6) of S. The statement says in
this way which mandate state the signer took into account, and since the
statement is signed, it is the signer's evidence of that state. When the salt and
S are disclosed, a reviewer recomputes `statementCommitment`, compares it with the
signed statement, and checks S by replaying the mandate from its timelines.

**What the signer keeps.** For every statement it signs, the signer keeps the
salt, or the means to derive it again, and S, or the means to reproduce it: the
mandate and the entries of the timelines it depends on up to K.

**Evaluating an earlier state.** S is the mandate's state strictly before K, and
the signer evaluates S whenever it signs, which may be after the mandate has taken
later inputs, timer firings, cancellations or replacements. For S it MUST
determine the timer firings applied in S and the registrations pending in S
(Time §5): those created by an input that S includes and not fired, cancelled,
replaced or invalidated by an input that S includes. Likewise the documents S
embeds and the timelines it depends on are those of S, not of a later state of
the mandate. A host whose Time runtime keeps only its current pending queue
cannot do this. A host that runs a signer keeps, with each registration's
durable progress (Time §8), the order key of the input that created it and of the
input that gave it its terminal disposition, or recomputes them from the history
it retains. A signer that cannot determine them for S gives no verdict.

**Resources.** The Language sets no ceiling on the size, depth or count of valid
content (LANG-LIMIT), and this text sets none. The represented party MAY write a
Rejection Entry for an operation whose evaluation would exceed the signer's own
budget.

## 10. Keys and signatures

### 10.1 Well-formed key

An Ed25519 public key of the channel is well formed only if all hold:

1. it is 32 bytes written as 64 hex characters;
2. the bytes decode to a point of edwards25519 as RFC 8032 §5.1.3 states;
3. the encoding is canonical: the 255-bit little-endian y is below 2^255 − 19, and
   bit 255 is clear when x = 0;
4. the point is not of small order. Given 3, exactly these eight encodings are
   refused:

       0100000000000000000000000000000000000000000000000000000000000000
       ecffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff7f
       0000000000000000000000000000000000000000000000000000000000000000
       0000000000000000000000000000000000000000000000000000000000000080
       26e8958fc2b227b045c3f489f2ef98f0d5dfac05d3c63339b13802886d53fc05
       26e8958fc2b227b045c3f489f2ef98f0d5dfac05d3c63339b13802886d53fc85
       c7176a703d4dd84fba3c0b760d10670f2a2053fa2c39ccc64ec7fd7792ac037a
       c7176a703d4dd84fba3c0b760d10670f2a2053fa2c39ccc64ec7fd7792ac03fa

A point that is the sum of a point of prime order and a point of small order is
not refused. The rule changes nothing in how Coordination verifies a provider's
signature.

*Note.* RFC 8032 decoding already fails in the cases of condition 3; they are
stated because common libraries decode leniently.

### 10.2 Accepted signature

This rule holds for the signature of a statement. A signature is 64 bytes, R
followed by s, over a message under a well-formed key P. It is accepted only if
all hold:

1. s, read as a little-endian integer, is below the group order L;
2. R decodes to a point of edwards25519 and is not of small order;
3. the encoding of [s]G − [k]P equals the 32 bytes of R, where G is the base point
   and k = SHA-512(R || P || message) read as a little-endian integer and reduced
   modulo L.

This is the equation without the cofactor, compared on encodings. A signature made
by a signer that follows RFC 8032 is accepted.

## 11. Not decided in this preview

- A deadline, or another rule that ends the wait for an operation that the
  represented party does not decide (§7). This is the most consequential open
  point: without it a party whose policy is to wait, or that never decides, holds
  the whole document (§1, Trust and waiting).
- Whether the reason of a rejection is visible to the document's contracts.
- The precedence among rejection reasons where several apply to one E, beyond
  the order of the steps of §7.
- Whether a processor records an entry of T that comes after the entry that
  decided E.
- How a participant supplies T, and how a channel added later gets its T.
- Skipping an entry of T that cannot be admitted (§5); today it blocks T, also
  a Statement Entry whose content does not conform to its typed schema.
- The retention period of what the signer keeps and the procedure of a review of
  a disclosed mandate.
