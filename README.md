# Blue packages

One current package set lives at the repository root. `PACKAGE-SOURCES.json` selects source directories; `PACKAGES.json` pins the built archives. `PUBLIC-CLAUSES.json` is the public catalogue: 13 feature families, including one payment family with provider-specific variants.

The tutorial introduces Activation and reusable clauses. The example guide identifies native walkthroughs and pins historical payment sources. Current Payment preparation uses Documents, and authoritative payment outcomes belong to the Payment Instruction. [Clause tutorial](docs/clauses-tutorial.md) · [Application examples](examples/apps/README.md)

Three commercial agreements show the Catalog Clause in a direct sale, a standing supply agreement and an event with two suppliers. [Commercial agreement examples](examples/commerce/README.md)

The [package usage guide](docs/using-packages.md) covers catalogue selection and the supported mapping for Connections before activation.

The foundations are Language, BEX, Contracts (deterministic final gas, 10,000,000 maximum), Coordination, Time and Mandates. **Mandates remains its own package, `blue-mandates`.** Business packages do not redefine native execution, transport or delegation.

`blue-execution-profile` adds the ordinary Language-only `Execution/Profile`
schema. Its [integration contract](docs/execution-profile-contract.md) describes
per-node selection and the separate Core implementation qualification. Adding
this schema changes neither existing native publications nor deployed defaults.

`blue-private-mandates` adds timeline channels with evidence, signed statements on an
evidence timeline and a mandate commitment authority on top of the exact current
Coordination and Mandates publications. It is [additive](docs/private-mandates-evidence.md):
no existing publication changes, and native support is a separate Core qualification.
`PACKAGE-SOURCES.json` lists it with the foundations because it is a native protocol
package that Core runs, like Coordination and Time, not a business package; it is a
preview and not frozen.

## Runtime editions

The standard source tree, build and release preparation use **Access Events**.
Contracts and Coordination retain the exact Access Events native identities.
Compatible business fixes are rebuilt from current authored sources; see the
[publication comparison](docs/access-events-default.md).

Demand builds and release preparation are deferred until Demand is enabled again.
The build, release and qualification commands operate only on Access Events.
Historical Demand publication bytes are preserved without a parallel source tree;
see [reactivation provenance](docs/demand-reactivation.md). No command uploads or
deploys a runtime. Existing documents keep their runtime.

## Build and verify

```sh
# Java 21 and a qualified Blue Java runtime classpath are required.
BLUE_JAVA_CLASSPATH=... python3 tools/build_final_gas.py all
python3 tools/sync_catalogues.py
python3 tools/release.py check
python3 tools/check_payment_family.py
python3 tools/check_clause_tutorial.py
python3 -m unittest discover -s tools -p 'test_release.py'
```

The builder packages the BEX authored in `.blue` files. It does not generate business logic in JavaScript. Java execution and authenticated integration tests live in the companion Core checkout. The isolated runner uses `blue.core.ClauseAppsExamples`; full Core validation uses `bash scripts/check.sh`.

The final-gas edition enforces every charge but omits per-charge receipt histories.
It has new exact identities; existing documents must keep their original runtime.
See [Contracts migration](blue-contracts/MIGRATION.md).

[Semantic cards](docs/semantic-cards.md) can be prepared locally and committed with
package changes. GitHub generates only exact type BlueIds missing from both the
repo and S3, then publishes committed cards independently of package releases.

Core integration must explicitly select the matching Access Events or Demand
runtime and catalogue. Package build and release preparation do not import into
Core, change deployed defaults, or qualify a production rollout.

These are unpublished candidates, not a production certification or a live financial service. See the tutorial for execution boundaries and the distinction between protocol requests and confirmed external outcomes.
