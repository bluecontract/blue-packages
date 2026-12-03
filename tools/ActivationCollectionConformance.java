import blue.coordination.AuthoringRuntime;
import blue.core.CollectionInputPreparation;
import blue.core.CompositionPackages;
import blue.language.next.WireData;
import blue.packages.QualificationRuntime;
import java.nio.file.Path;
import java.util.*;

/** Signs the exact candidate produced by real generated Activation operations. */
public final class ActivationCollectionConformance {
  private static final String CATALOG = "/terms/catalog";
  private static final String SECTIONS = "/terms/sections";
  private static final String TERMS_REF = "/activation/terms/ref";
  private static final String PROPOSAL = "/activation/negotiation/proposal";

  static Map<String, Object> m(Object... pairs) { return OperationInputConformance.m(pairs); }
  static void require(boolean condition, String message) { OperationInputConformance.require(condition, message); }

  static Object validator() {
    return WireData.parse("""
        args:
          candidate: {}
          current: {}
          role: {type: Text}
        expr:
          $or:
          - {$eq: [{$var: role}, seller]}
          - $eq:
            - {$var: {name: candidate, path: /terms/catalog/entries/payment/baseAmount}}
            - {$var: {name: current, path: /terms/catalog/entries/payment/baseAmount}}
        """, "yaml");
  }

  static Map<String, Object> source(int count, Object validator, List<String> allowedPaths,
                                    Map<String, Object> collectionPaths) {
    var channels = m();
    var parties = m();
    for (String role : List.of("seller", "partner")) {
      var channel = m("type", "Contracts/External Channel", "event", m("source", role));
      channels.put(role, channel);
      parties.put(role, m("type", "Parties/Party", "lead", m("channel", channel), "readerKeys", List.of("reader-" + role)));
    }
    var entries = m("payment", m("baseAmount", 4500, "discount", 5));
    for (int i = 1; i < count; i++) {
      entries.put("item-" + i, m("baseAmount", 2450 + i, "discount", 3, "label", "Standard catalogue entry " + i));
    }
    var termTypes = m("catalog", m("entries", m("type", "Dictionary")), "commission", m("type", "Integer"),
        "sections", m("type", "List", "itemType", m("id", m("type", "Text"), "title", m("type", "Text"), "body", m("type", "Text"))));
    var terms = m("type", termTypes, "catalog", m("entries", entries),
        "sections", List.of(m("id", "first", "title", "First", "body", "Old body")), "commission", 1000);
    var negotiation = m("allowedPaths", allowedPaths, "collectionPaths", collectionPaths);
    if (validator != null) negotiation.put("collectionValidator", validator);
    var parameters = m("parties", parties, "required", List.of("seller", "partner"), "negotiation", negotiation);
    return m("name", "Native collection negotiation " + count, "type", "Agreements/Agreement with Clauses",
        "contracts", channels, "terms", terms, "clauses", m("activation", m("type", "Activation/Activation Clause", "parameters", parameters)));
  }

  static Map<String, Object> typedList(String itemType, Object... items) {
    return m("type", "List", "itemType", itemType, "items", Arrays.asList(items));
  }

  static Map<String, Object> patch(String op, String path, Object... replacement) {
    var patch = m("type", "Activation/Collection Patch", "op", op, "path", path);
    if (replacement.length != 0) patch.put("replacement", replacement[0]);
    return patch;
  }

  static Map<String, Object> edit(String path, Object... patches) {
    return m("type", "Activation/Term Change", "path", path, "patches", typedList("Activation/Collection Patch", patches));
  }

  static Map<String, Object> proposal(Object base, String id, String supersedes, Object... changes) {
    var request = m("type", "Activation/Terms Proposal Input", "proposalId", id, "baseTermsRef", base,
        "changes", typedList("Activation/Term Change", changes));
    if (supersedes != null) request.put("supersedes", supersedes);
    return request;
  }

  static Map<String, Object> select(String id, Object ref) {
    return m("type", "Activation/Terms Selection Input", "proposalId", id, "termsRef", ref);
  }

  static void run(AuthoringRuntime runtime, CompositionPackages packages, int count) throws Exception {
    var processor = runtime.processor(packages.language());
    var initialized = processor.initialize(source(count, validator(), List.of(CATALOG, SECTIONS, "/terms/commission"),
        m(CATALOG, "object", SECTIONS, "list")));
    require(initialized.status().equals("APPLIED"), "Initialize " + count + ": "
        + initialized.receipt() + " " + initialized.observations());
    var document = initialized.document();
    Object base = processor.read(document, TERMS_REF);
    var baseAmount = edit(CATALOG, patch("replace", "/entries/payment/baseAmount", 5000));
    var denied = processor.process(document, OperationCatalogConformance.event(document, "partner", "proposeChanges_partner",
        proposal(base, "wrong-role", null, baseAmount)), 1);
    require(!denied.status().equals("APPLIED"), "Role restriction: " + denied.receipt());

    var change = edit(CATALOG, patch("replace", "/entries/payment/discount", 7));
    var first = processor.process(document, OperationCatalogConformance.event(document, "partner", "proposeAndActivate_partner",
        proposal(base, "first", null, change)), 2);
    require(first.status().equals("APPLIED"), "Sparse collection proposal: " + first.receipt() + " " + first.observations());
    document = first.document();
    Object firstRef = processor.read(document, PROPOSAL + "/termsRef");
    require(!Objects.equals(base, firstRef), "Proposal must have its own exact ref");
    require(Boolean.TRUE.equals(processor.read(document, PROPOSAL + "/approvals/partner")), "Proposer signed selected version");
    require(processor.read(document, CATALOG + "/entries/payment/discount").toString().equals("5"), "Terms stay unchanged after one vote");

    var updated = proposal(base, "second", "first",
        edit(CATALOG, patch("replace", "/entries/payment/discount", 11), patch("add", "/entries/a~1b~0c", m("baseAmount", 900, "discount", 8))),
        edit(SECTIONS, patch("remove", "/0"), patch("add", "/-", m("id", "second", "title", "Second", "body", "New body"))));
    var second = processor.process(document, OperationCatalogConformance.event(document, "seller", "proposeAndActivate_seller", updated), 3);
    require(second.status().equals("APPLIED"), "Replace proposal: " + second.receipt() + " " + second.observations());
    document = second.document();
    Object secondRef = processor.read(document, PROPOSAL + "/termsRef");
    require(!Objects.equals(firstRef, secondRef), "Superseding changes must get new identity");
    require(!Boolean.TRUE.equals(processor.read(document, PROPOSAL + "/approvals/partner")), "Prior vote is absent from superseding proposal");

    var stale = processor.process(document, OperationCatalogConformance.event(document, "partner", "activate_partner", select("first", firstRef)), 4);
    require(!stale.status().equals("APPLIED"), "Stale selection: " + stale.receipt());

    var finalVote = processor.process(document, OperationCatalogConformance.event(document, "partner", "activate_partner", select("second", secondRef)), 5);
    require(finalVote.status().equals("APPLIED"), "Final vote: " + finalVote.receipt() + " " + finalVote.observations());
    document = finalVote.document();
    require(Boolean.TRUE.equals(processor.read(document, "/activation/active")), "Both roles activate same terms");
    require(secondRef.equals(processor.read(document, TERMS_REF)), "Effective terms use reviewed candidate identity");
    require(processor.read(document, CATALOG + "/entries/payment/discount").toString().equals("11"), "Selected discount installed");
    require(processor.read(document, CATALOG + "/entries/a~1b~0c/baseAmount").toString().equals("900"), "Escaped SKU installed");
    if (count > 1) require(processor.read(document, CATALOG + "/entries/item-1/discount").toString().equals("3"), "Untouched SKU preserved");
    require("second".equals(processor.read(document, SECTIONS + "/0/id")), "Section replacement preserved position");
    require(processor.read(document, SECTIONS + "/1") == blue.bex.Values.UNDEFINED, "Exactly one section after remove/add");
    System.out.println("PASS collection signatures, protected proposer role, stale vote and sparse map/list editing at catalogue size " + count);
    System.out.println("Native gas at size " + count + ": initialize=" + initialized.observations().get("gas")
        + " initial vote=" + first.observations().get("gas") + " superseding vote=" + second.observations().get("gas")
        + " final vote=" + finalVote.observations().get("gas"));
  }

  static void boundary(AuthoringRuntime runtime, CompositionPackages packages) throws Exception {
    var processor = runtime.processor(packages.language());
    var controls = "/terms/payment/settlement";
    var bad = processor.initialize(source(1, validator(), List.of(controls), m(controls, "object")));
    require(!bad.status().equals("APPLIED"), "Nested payment-controlled data root must fail closed");
    var missing = processor.initialize(source(1, null, List.of(CATALOG), m(CATALOG, "object")));
    require(!missing.status().equals("APPLIED"), "Collection policy requires authored semantic validator");
    var overlap = processor.initialize(source(1, validator(), List.of(CATALOG, CATALOG + "/entries"), m(CATALOG, "object")));
    require(!overlap.status().equals("APPLIED"), "Collection scope may not overlap another selected root");
    var initialized = processor.initialize(source(1, validator(), List.of(CATALOG), m(CATALOG, "object")));
    require(initialized.status().equals("APPLIED"), "Boundary fixture: " + OperationInputConformance.initializationDiagnostic(processor, initialized));
    var document = initialized.document();
    Object base = processor.read(document, TERMS_REF);
    var requests = List.of(
        edit(SECTIONS, patch("remove", "/0")),
        edit(CATALOG, patch("replace", "/entries/payment/type", "Text")),
        edit(CATALOG, patch("add", "/entries/payload", m("type", "Contracts/External Channel", "event", m("source", "seller")))),
        edit(CATALOG, patch("add", "/entries/list-metadata",
            m("type", "List", "itemType", "Text", "items", List.of("hidden metadata")))),
        edit(CATALOG, patch("add", "/entries/scalar-metadata",
            m("leaf", m("type", "Text", "value", "plain text", "description", "hidden annotation")))),
        edit(CATALOG, patch("add", "/entries/no-such-parent/path", 1)),
        edit(CATALOG, patch("add", "/entries/payment", 1)),
        edit(CATALOG, patch("replace", "/entries/bad~3escape", 1)));
    int index = 0;
    for (var request : requests) {
      var rejected = processor.process(document, OperationCatalogConformance.event(document, "seller", "proposeChanges_seller",
          proposal(base, "bad-" + index, null, request)), 1 + index);
      require(!rejected.status().equals("APPLIED"), "Invalid scoped edit " + index + ": " + rejected.receipt());
      index++;
    }
    System.out.println("PASS invalid collection declarations, undeclared roots, executable metadata and invalid patch targets");
  }

  static void externalValidator(AuthoringRuntime runtime, CompositionPackages packages) throws Exception {
    var processor = runtime.processor(packages.language());
    var validator = WireData.parse("""
        args:
          candidate: {}
          current: {}
          role: {type: Text}
        expr:
          $call:
            function: validatePositiveInteger
            args:
              candidate: {$var: {name: candidate, path: /terms/catalog/entries/payment/baseAmount}}
              error: CATALOG_BASE_AMOUNT
        """, "yaml");
    var source = source(1, validator, List.of(CATALOG), m(CATALOG, "object"));
    var clauses = CompositionPackages.obj(source.get("clauses"));
    var activation = CompositionPackages.obj(clauses.get("activation"));
    var parameters = CompositionPackages.obj(activation.get("parameters"));
    var negotiation = CompositionPackages.obj(parameters.get("negotiation"));
    negotiation.put("collectionValidatorLibrary", m("type", "Commerce/Catalog Functions"));
    var initialized = processor.initialize(source);
    require(initialized.status().equals("APPLIED"), "Exact validator library: " + initialized.observations());
    var document = initialized.document();
    Object base = processor.read(document, TERMS_REF);
    var full = m("type", "Activation/Term Change", "path", CATALOG, "replacement",
        m("entries", m("payment", m("baseAmount", 9900, "discount", 5))));
    var proposed = processor.process(document, OperationCatalogConformance.event(document, "seller", "proposeChanges_seller",
        proposal(base, "full", null, full)), 1);
    require(proposed.status().equals("APPLIED"), "Exact library validates whole replacement: " + proposed.observations());
    System.out.println("PASS whole replacement with exact inherited Commerce validator library");
  }

  static void canonicalPayloads(AuthoringRuntime runtime, CompositionPackages packages) throws Exception {
    var processor = runtime.processor(packages.language());
    var contract = source(1, validator(), List.of(CATALOG, SECTIONS, "/terms/commission"),
        m(CATALOG, "object", SECTIONS, "list"));
    var termTypes = CompositionPackages.obj(CompositionPackages.obj(contract.get("terms")).get("type"));
    termTypes.put("sections", m("type", "List"));
    var initialized = processor.initialize(contract);
    require(initialized.status().equals("APPLIED"), "Collection request fixture initializes");
    var document = initialized.document();
    var base = processor.read(document, TERMS_REF);
    var appended = m("title", "New section", "body", "A new agreement.");
    var withId = m("id", "11111111-1111-4111-8111-111111111111", "title", "With ID", "body", "Stable identity.");
    var edited = m("title", "Edited title", "body", "A new agreement.");
    var changes = List.of(
        edit(SECTIONS, patch("add", "/-", appended), patch("add", "/-", withId),
            patch("replace", "/1/title", "Edited title"), patch("remove", "/0")),
        m("type", "Activation/Term Change", "path", SECTIONS, "replacement", List.of(appended, withId)),
        m("type", "Activation/Term Change", "path", SECTIONS, "replacement", List.of()),
        m("type", "Activation/Term Change", "path", CATALOG, "replacement",
            m("entries", m("payment", m("baseAmount", 4500, "discount", 9)))),
        m("type", "Activation/Term Change", "path", "/terms/commission", "replacement", 1100));
    var expected = List.of(List.of(edited, withId), List.of(appended, withId), List.of(),
        m("entries", m("payment", m("baseAmount", 4500, "discount", 9))), 1100);
    for (int index = 0; index < changes.size(); index++) {
      var change = changes.get(index);
      var id = "canonical-" + index;
      var before = processor.process(document, CollectionInputPreparation.event(packages, processor, document,
          "seller", "proposeAndActivate_seller", proposal(base, id, null, change)), 1 + index * 2L);
      require(before.status().equals("APPLIED"), id + " prepared proposal executes: " + before.observations());
      var selected = processor.read(before.document(), PROPOSAL + "/termsRef");
      var after = processor.process(before.document(), CollectionInputPreparation.event(packages, processor, before.document(),
          "partner", "activate_partner", select(id, selected)), 2 + index * 2L);
      require(after.status().equals("APPLIED"), id + " exact counterparty approval executes: " + after.observations());
      var effective = processor.read(after.document(), (String) change.get("path"));
      require(WireData.write(expected.get(index)).equals(WireData.write(effective)),
          id + " retains exactly the supplied data: " + WireData.write(effective));
    }
    var malicious = edit(SECTIONS, patch("add", "/-", m("type", "Contracts/External Channel", "event", m("source", "seller"))));
    var rejected = processor.process(document, CollectionInputPreparation.event(packages, processor, document,
        "seller", "proposeChanges_seller", proposal(base, "metadata", null, malicious)), 13);
    require(!rejected.status().equals("APPLIED"), "Prepared executable metadata cannot enter collection data");
    require(document.identity().equals(rejected.document().identity()), "Unsafe input leaves the document intact");
    System.out.println("PASS canonical Activation append, edit, remove, list and map replacement, scalar replacement and metadata boundary");
  }

  public static void main(String[] args) throws Exception {
    var root = Path.of(args[0]);
    boolean canonical = args.length > 1 && args[1].equals("canonical");
    var selected = root.resolve(canonical || args.length < 2 ? "PACKAGES.json" : args[1]);
    var packages = CompositionPackages.published(root, selected);
    try (var runtime = new AuthoringRuntime(QualificationRuntime.bindings())) {
      if (canonical) {
        canonicalPayloads(runtime, packages);
        return;
      }
      if (args.length < 3) {
        run(runtime, packages, 1);
        run(runtime, packages, 250);
        boundary(runtime, packages);
      }
      externalValidator(runtime, packages);
    }
  }
}
