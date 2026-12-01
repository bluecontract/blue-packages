# Amendments

Authored native Blue proposal package. See the top-level evidence and catalogue for tested scope. No JavaScript business interpreter.

An agreement author can configure stock `Amendments/Amendments Clause` to
validate replacements with a named function in a reusable Compute Definition.

```yaml
parameters:
  replacementValidator:
    definition:
      type: Commerce/Catalog Functions
    function: validateCatalogReplacement
```

The pure BEX function receives `current` from the configured amendment path
and `replacement` from the proposal. It can fail with a domain error or return
`false` to reject. Amendments runs it before recording a new proposal and
before applying a fully approved proposal, against the current value each time.
The agreement configuration selects the exact definition. Operation requests
supply the replacement value.

The validator runs in its own native Compute scope with the library's own
functions and constants. The workflow commits the original amendment effects
only after validation succeeds. Omitting `replacementValidator` uses the
clause's default validation, including any existing `replacementSchema`.

An agreement can list collection roots in `parameters.collections` alongside
their existing entries in `parameters.paths`. A proposal names the root in
`path` and supplies `expectedRevision`, `proposalId`, and either `replacement`
or a list of `patches`. Patches apply in order and use `add`, `replace`, or
`remove` with a JSON Pointer relative to the root. `add` and `replace` require
`replacement`. Use `/-` to append a list item.

The pending proposal records the materialized candidate and the BlueId of its
base collection. The effective collection advances only after all configured
approvers consent and the base still matches. A `collectionValidator` uses the
same definition reference format as `replacementValidator`. It receives
`current`, `replacement`, `path`, and the original proposal's `actor` and
`operation`. Both validators run when configured for a collection.

The author can bind the `reject` action for configured approvers. It takes
the exact pending `proposalId`, closes that proposal, and reserves its ID.
The effective revision and existing approvals on the agreement are preserved.

See [payment-family integration](../docs/payment-family.md) for the tested
package selection and boundaries.
