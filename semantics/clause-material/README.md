# Experimental clause material for Document Generator v2

The v2 development snapshot contains 82 clause cards and 31 supporting
type cards from `a98b6bafdb0de00fc0fd210d82afc8fa4c4f6cfb`. The reviewed
card files, their schema and the adoption record preserve that revision's bytes.
`definitions.json` records each exact definition reference and the SHA-256 of
its canonical JSON from the pinned package records. Where a package advanced
in the collection negotiation update, the prior archives are available under
`retained/pre-collection-negotiation/`.

Use this snapshot as the editable v2 development set. Use the saved D60
benchmark inputs when reproducing reported D60 results. That benchmark
applies its own projected card revisions for 16 of the same BlueIds.

The [public semantic-card pipeline](../../docs/semantic-cards.md) serves the
current generator. It discovers changed exported types by BlueId, commits the
current-format cards in `semantics/cards/` through a PR, and publishes them as
`<typeBlueId>.json` in S3. Development of v2 uses this directory and the manual
commands below. The v2 data is outside the input paths of those workflows.

## Validate and export locally

Use Python 3.13 from the repository root.

```sh
python3.13 -m venv .venv
.venv/bin/python -m pip install -r tools/semantic-requirements.txt
.venv/bin/python tools/clause_material.py check
.venv/bin/python -m unittest discover -s tools -p test_clause_material.py
.venv/bin/python tools/clause_material.py export --output build/semantic-material
```

Provide the export directory to the separate Business v2 development checkout.
Its index is `clause-material/v1/index.json` with format
`blue.clause-material-index/1`. Every index entry maps an exact type BlueId to
the SHA-256 of its card bytes. The local object path is
`clause-material/v1/<blueId>/<sha256>.json`. The unchanged snapshot exports
index SHA-256 `0ba28911680881c91bc9e89da5db5af26b337e17f9e830f6c93286d4d067cebc`.
Re-exporting after an edit writes the new object and advances the local index.
Previously exported objects remain available by hash.

## Edit a card

The [Commission Clause example](cards/6BgNZeXVuLh3LRkUJAQLaYbBXRKb8X1FDFTerAhQX1oq.json)
uses the `blue.clause-material/2` schema. The file name and `blueId` identify
the exact clause definition. `materialRevision` tracks changes to the card for
that identity. `sources.definition` names the corresponding archive record.
`semanticText` groups shared meaning into sourced topics. Fields such as
`reads`, `overview` and `terms` provide structured material to v2's task-specific
projections.

When revising a card, retain its exact BlueId and definition reference, advance
`materialRevision`, and write canonical JSON with sorted keys, two-space
indentation, UTF-8 and a final newline. Validate and export again. Review
edited meanings against the exact package record. A changed clause definition
has a new BlueId and requires a separately reviewed addition to the v2 card and
definition inventories. The frozen v2 inventory stays independent of new
package versions on main. The active semantic pipeline still discovers and
covers those versions.
