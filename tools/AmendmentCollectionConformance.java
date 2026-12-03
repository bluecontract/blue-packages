import blue.bex.Values;
import blue.contracts.ClauseGasProbe;
import blue.contracts.Contracts;
import blue.coordination.AuthoringRuntime;
import blue.core.CollectionInputPreparation;
import blue.core.CompositionPackages;
import blue.language.next.WireData;
import blue.packages.QualificationRuntime;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Exercises stock collection amendment actions and exact validator definitions in Core. */
public final class AmendmentCollectionConformance {
  private static final String CATALOG = "/catalog";
  private static final String SECTIONS = "/sections";
  private static final String PENDING = "/amendments/proposal";
  private static final String REVISION = "/amendments/revision";

  private static Map<String, Object> m(Object... pairs) {
    return OperationInputConformance.m(pairs);
  }

  private static Map<String, Object> workflow(String party) {
    return m("on", "workflow", "party", party, "input", true);
  }

  private static Map<String, Object> validator(String function, String source) {
    return m("definition", m("type", m("type", "Contracts/Compute Definition",
        "functions", m(function, WireData.parse(source, "yaml")))), "function", function);
  }

  private static Map<String, Object> source() {
    var channels = m();
    var parties = m();
    for (String role : List.of("seller", "partner", "observer")) {
      var channel = m("type", "Contracts/External Channel", "event", m("source", role));
      channels.put(role, channel);
      parties.put(role, m("type", "Parties/Party", "lead", m("channel", channel), "readerKeys", List.of("reader-" + role)));
    }
    var replacementValidator = validator("validateReplacement", """
        args: {current: {}, replacement: {}}
        expr: {$gte: [{$var: {name: replacement, path: /kayak/price}}, 0]}
        """);
    var collectionValidator = validator("validateRole", """
        args: {actor: {type: Text}, operation: {type: Text}, path: {type: Text}, current: {}, replacement: {}}
        expr:
          $or:
          - {$and: [{$eq: [{$var: actor}, seller]}, {$eq: [{$var: operation}, proposeCatalog]}]}
          - $eq:
            - {$var: {name: current, path: /kayak/price}}
            - {$var: {name: replacement, path: /kayak/price}}
        """);
    var parameters = m("approvers", List.of("seller", "partner"), "paths", List.of(CATALOG),
        "collections", List.of(CATALOG), "replacementValidator", replacementValidator,
        "collectionValidator", collectionValidator);
    var bindings = m("editable", "/activation/active",
        "propose", m("proposeCatalog", workflow("seller"), "proposeDiscount", workflow("partner")),
        "approve", m("acceptSeller", workflow("seller"), "acceptPartner", workflow("partner")),
        "reject", m("rejectPartner", workflow("partner"), "rejectObserver", workflow("observer")));
    return m("type", "Agreements/Agreement with Clauses", "contracts", channels,
        "catalog", m("kayak", m("price", 11000, "discount", 5), "bike", m("price", 4000, "discount", 3)),
        "sections", List.of(m("id", "first", "body", "Original")), "scalar", 10,
        "clauses", m(
            "activation", m("type", "Activation/Activation Clause",
                "parameters", m("parties", parties, "required", List.of("seller", "partner"))),
            "amendments", m("type", "Amendments/Amendments Clause", "parameters", parameters, "bindings", bindings),
            "sectionsAmendments", m("type", "Amendments/Amendments Clause",
                "parameters", m("approvers", List.of("seller", "partner"), "paths", List.of(SECTIONS), "collections", List.of(SECTIONS)),
                "bindings", m("state", "/sectionsAmendments", "editable", "/activation/active",
                    "propose", m("proposeSections", workflow("partner")),
                    "approve", m("approveSectionsPartner", workflow("partner"), "approveSectionsSeller", workflow("seller")))),
            "alternate", m("type", "Amendments/Amendments Clause",
                "parameters", m("approvers", List.of("seller"), "paths", List.of(CATALOG, "/scalar")),
                "bindings", m("state", "/alternateAmendments", "editable", "/activation/active",
                    "propose", m("proposeAlternate", workflow("seller")),
                    "approve", m("approveAlternate", workflow("seller"))))));
  }

  private static Map<String, Object> proposal(String id, int revision, String path, String field, Object change) {
    return m("type", "Amendments/Amendment Input", "expectedRevision", revision, "path", path,
        "proposalId", id, field, change);
  }

  private static Map<String, Object> replace(String path, Object replacement) {
    return m("op", "replace", "path", path, "replacement", replacement);
  }

  private static final class Scenario {
    private final Contracts processor;
    private final CompositionPackages packages;
    private Contracts.Document document;
    private long timestamp = 0;

    Scenario(Contracts processor, CompositionPackages packages) {
      this.processor = processor;
      this.packages = packages;
      var initialized = processor.initialize(source());
      equal("APPLIED", initialized.status(), () -> OperationInputConformance.initializationDiagnostic(processor, initialized));
      document = initialized.document();
    }

    Object read(String path) { return processor.read(document, path); }

    void expect(String path, Object value) {
      equal(value, read(path), () -> path);
    }

    void applied(String actor, String operation, Object request) {
      apply(operation, OperationCatalogConformance.event(document, actor, operation, request));
    }

    void appliedPrepared(String actor, String operation, Object request) {
      apply(operation, CollectionInputPreparation.event(packages, processor, document, actor, operation, request));
    }

    private void apply(String operation, Object event) {
      var result = processor.process(document, event, ++timestamp);
      equal("APPLIED", result.status(), () -> operation + " " + ClauseGasProbe.diagnostic(result));
      document = result.document();
    }

    void rejected(String actor, String operation, Object request, String reason) {
      var event = OperationCatalogConformance.event(document, actor, operation, request);
      var result = processor.process(document, event, ++timestamp);
      equal("FAILED", result.status(), () -> operation + " " + ClauseGasProbe.diagnostic(result));
      equal(document.identity(), result.document().identity(), () -> operation + " left the snapshot unchanged");
      try {
        ClauseGasProbe.diagnose(processor, document, event, timestamp);
        throw new AssertionError("Missing failure " + reason);
      } catch (blue.bex.BexError | blue.contracts.ContractException failure) {
        equal(reason, failure.getMessage(), () -> operation + " " + failure);
      }
    }
  }

  private static void equal(Object expected, Object actual, java.util.function.Supplier<String> context) {
    boolean same = expected instanceof Number && actual instanceof Number
        ? expected.toString().equals(actual.toString()) : Objects.equals(expected, actual);
    if (!same) throw new AssertionError(context.get() + " expected " + expected + " but got " + actual);
  }

  public static void main(String[] args) throws Exception {
    var root = Path.of(args[0]);
    var selected = root.resolve(args.length > 1 ? args[1] : "PACKAGES.json");
    var packages = CompositionPackages.published(root, selected);
    try (var runtime = new AuthoringRuntime(QualificationRuntime.bindings())) {
      var test = new Scenario(runtime.processor(packages.language()), packages);
      var discount = proposal("discount", 1, CATALOG, "patches", List.of(replace("/kayak/discount", 7)));
      test.applied("seller", "approve_seller", m("revision", 1));
      test.applied("partner", "approve_partner", m("revision", 1));
      test.expect("/activation/active", true);
      test.expect("/activation/approved/seller", true);
      test.expect("/activation/approved/partner", true);
      var accepted = test.read("/activation/approved");

      var reprice = List.of(replace("/kayak/price", 13000));
      test.rejected("partner", "proposeDiscount", proposal("invalid-role", 1, CATALOG, "patches", reprice),
          "INVALID_AMENDMENT_REPLACEMENT");
      test.rejected("seller", "proposeCatalog", proposal("invalid-price", 1, CATALOG, "patches",
          List.of(replace("/kayak/price", -1))), "INVALID_AMENDMENT_REPLACEMENT");
      test.rejected("seller", "proposeCatalog", proposal("wrong-root", 1, "/contracts", "patches", reprice),
          "FIELD_NOT_AMENDABLE");
      test.rejected("seller", "proposeCatalog", proposal("control-field", 1, CATALOG, "patches",
          List.of(replace("/kayak/type", "Contracts/External Channel"))), "PROTECTED_COLLECTION_TERMS");
      test.rejected("seller", "proposeCatalog", proposal("executable-value", 1, CATALOG, "patches",
          List.of(m("op", "add", "path", "/injected", "replacement", m("$call", m("function", "unknown"))))),
          "PROTECTED_COLLECTION_TERMS");

      test.applied("partner", "proposeDiscount", discount);
      test.expect(PENDING + "/replacement/kayak/discount", 7);
      test.expect(PENDING + "/actor", "partner");
      test.expect(PENDING + "/operation", "proposeDiscount");
      test.applied("partner", "acceptPartner", m("proposalId", "discount"));
      test.expect(CATALOG + "/kayak/discount", 5);
      test.expect(REVISION, 1);

      test.rejected("observer", "rejectObserver", m("proposalId", "discount"), "APPROVER_REQUIRED");
      test.rejected("partner", "rejectPartner", m("proposalId", "wrong"), "PROPOSAL_CHANGED");
      test.applied("partner", "rejectPartner", m("proposalId", "discount"));
      test.expect(PENDING + "/id", Values.UNDEFINED);
      test.expect(REVISION, 1);
      test.expect("/activation/active", true);
      test.expect("/activation/approved", accepted);
      test.rejected("seller", "acceptSeller", m("proposalId", "discount"), "PROPOSAL_CHANGED");
      test.rejected("partner", "rejectPartner", m("proposalId", "discount"), "PROPOSAL_CHANGED");
      test.rejected("partner", "proposeDiscount", discount, "PROPOSAL_ID_USED");

      test.applied("seller", "proposeCatalog", proposal("reprice", 1, CATALOG, "patches", reprice));
      test.applied("seller", "acceptSeller", m("proposalId", "reprice"));
      test.expect(CATALOG + "/kayak/price", 11000);
      test.applied("partner", "acceptPartner", m("proposalId", "reprice"));
      test.expect(CATALOG + "/kayak/price", 13000);
      test.expect(CATALOG + "/bike/price", 4000);
      test.expect(REVISION, 2);

      var appended = m("title", "New title", "body", "Updated");
      var withId = m("id", "second", "title", "With ID", "body", "Stable identity");
      var edited = m("title", "New title", "body", "Edited");
      var patches = m("type", "List", "items", List.of(
          m("op", "add", "path", "/-", "replacement", appended),
          m("op", "add", "path", "/-", "replacement", withId),
          replace("/1/body", "Edited"), m("op", "remove", "path", "/0")));
      test.appliedPrepared("partner", "proposeSections", proposal("sections", 1, SECTIONS, "patches", patches));
      test.appliedPrepared("partner", "approveSectionsPartner", m("proposalId", "sections"));
      test.appliedPrepared("seller", "approveSectionsSeller", m("proposalId", "sections"));
      test.expect(SECTIONS, List.of(edited, withId));
      test.appliedPrepared("partner", "proposeSections", proposal("replace-all", 2, SECTIONS, "replacement", List.of(withId)));
      test.appliedPrepared("partner", "approveSectionsPartner", m("proposalId", "replace-all"));
      test.appliedPrepared("seller", "approveSectionsSeller", m("proposalId", "replace-all"));
      test.expect(SECTIONS, List.of(withId));
      test.appliedPrepared("partner", "proposeSections", proposal("remove-all", 3, SECTIONS, "replacement", List.of()));
      test.appliedPrepared("partner", "approveSectionsPartner", m("proposalId", "remove-all"));
      test.appliedPrepared("seller", "approveSectionsSeller", m("proposalId", "remove-all"));
      test.expect(SECTIONS, List.of());
      test.expect("/sectionsAmendments/revision", 4);

      test.applied("partner", "proposeDiscount", proposal("stale-base", 2, CATALOG, "patches",
          List.of(replace("/kayak/discount", 8))));
      test.applied("partner", "acceptPartner", m("proposalId", "stale-base"));
      test.applied("seller", "proposeAlternate", proposal("outside", 1, CATALOG, "replacement",
          m("kayak", m("price", 15000, "discount", 5), "bike", m("price", 4000, "discount", 3))));
      test.applied("seller", "approveAlternate", m("proposalId", "outside"));
      test.rejected("seller", "acceptSeller", m("proposalId", "stale-base"), "AMENDMENT_BASE_CHANGED");
      test.expect(CATALOG + "/kayak/price", 15000);
      test.expect(CATALOG + "/kayak/discount", 5);
      test.expect(REVISION, 2);
      test.applied("partner", "rejectPartner", m("proposalId", "stale-base"));

      var whole = proposal("whole", 2, CATALOG, "replacement",
          m("kayak", m("price", 17000, "discount", 5), "bike", m("price", 4000, "discount", 3)));
      test.rejected("partner", "proposeDiscount", whole, "INVALID_AMENDMENT_REPLACEMENT");
      test.appliedPrepared("seller", "proposeCatalog", whole);
      test.appliedPrepared("seller", "acceptSeller", m("proposalId", "whole"));
      test.appliedPrepared("partner", "acceptPartner", m("proposalId", "whole"));
      test.expect(CATALOG + "/kayak/price", 17000);
      test.expect(REVISION, 3);
      test.appliedPrepared("seller", "proposeAlternate", proposal("scalar", 2, "/scalar", "replacement", 11));
      test.appliedPrepared("seller", "approveAlternate", m("proposalId", "scalar"));
      test.expect("/scalar", 11);
      test.expect("/activation/approved", accepted);
      System.out.println("PASS exact active collection amendments, proposer role and operation, two consents, refusal and stale-base handling");
    }
  }
}
